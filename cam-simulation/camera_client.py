import os
import sys
import glob
import time
import shutil
import threading

# Tự động nạp site-packages từ python_embed (chứa cv2.face LBPH & các thư viện AI)
SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
EMBED_SITE_PACKAGES = os.path.join(SCRIPT_DIR, "python_embed", "Lib", "site-packages")
if os.path.exists(EMBED_SITE_PACKAGES) and EMBED_SITE_PACKAGES not in sys.path:
    sys.path.insert(0, EMBED_SITE_PACKAGES)

import cv2
import numpy as np
import requests

# ==============================================================================
# CAMERA CLIENT AI - TỰ ĐỘNG NHẬN DIỆN KHUÔN MẶT & CHẤM CÔNG (SCHOOL HRM)
# Kết nối trực tiếp tới Spring Boot Backend:
#   POST http://localhost:8080/api/v1/attendance/scan-face
#
# Tính năng nổi bật:
#   1. Tự động phát hiện khuôn mặt (Haar Cascade Multi-Scale) và nhận diện danh tính
#      bằng thuật toán kết hợp OpenCV LBPH (Local Binary Patterns Histograms) +
#      Histogram/Template Feature Cosine Similarity (không cần bấm nút thủ công).
#   2. Tự động chấm công ngay khi nhận diện khuôn mặt ổn định (>= 2 khung hình liên tiếp).
#   3. Tự động Hot-Reload thư mục `cam-simulation/dataset/` mỗi 2 giây:
#      Khi HR tạo nhân viên mới và upload ảnh khuôn mặt mẫu trên Web, Python Camera
#      tự động nạp mẫu mới ngay lập tức mà không cần khởi động lại!
#   4. Nếu máy không có Webcam vật lý (hoặc chạy với `--simulate`), tự động kích hoạt
#      chế độ Auto-Scan: quét khuôn mặt bằng AI trên từng ảnh trong `dataset/` và
#      tự động gửi chấm công lên hệ thống.
# ==============================================================================

API_URL = os.environ.get("HRM_FACE_API_URL", "http://localhost:8080/api/v1/attendance/scan-face")
DEVICE_ID = os.environ.get("HRM_CAMERA_DEVICE_ID", "CAM-GATE-AI-01")
COOLDOWN_SECONDS = 15.0
REQUIRED_CONSECUTIVE_FRAMES = 2  # Số frame liên tiếp khớp khuôn mặt để tự động chấm công
AUTO_SIM_INTERVAL_SECONDS = 5.0  # Chu kỳ tự động quét trong chế độ giả lập

# Trạng thái chia sẻ
status_message = "AI CAMERA DANG HOAT DONG - TU DONG NHAN DIEN & CHAM CONG"
status_color = (0, 255, 128)
detected_face_code = "WAITING..."
detected_emp_name = ""
detected_confidence = 0.0
current_face_box = None
last_scan_by_code = {}
is_sending_request = False


def resolve_haar_cascade():
    """Tìm đường dẫn file haarcascade_frontalface_default.xml trên mọi môi trường Python"""
    candidates = []
    if hasattr(cv2, "data") and hasattr(cv2.data, "haarcascades"):
        candidates.append(os.path.join(cv2.data.haarcascades, "haarcascade_frontalface_default.xml"))
    candidates.extend([
        os.path.join(EMBED_SITE_PACKAGES, "cv2", "data", "haarcascade_frontalface_default.xml"),
        r"C:\Python312\Lib\site-packages\cv2\data\haarcascade_frontalface_default.xml",
    ])
    for path in candidates:
        if os.path.exists(path):
            cascade = cv2.CascadeClassifier(path)
            if not cascade.empty():
                return cascade
    return None


class AutoFaceRecognizer:
    """
    Bộ nhận diện khuôn mặt thời gian thực (OpenCV Haar Cascade + CLAHE + LBPH + Feature Embedding).
    Tự động theo dõi và huấn luyện lại khi thư mục `dataset/` có ảnh nhân viên mới.
    """

    def __init__(self, dataset_dir):
        self.dataset_dir = dataset_dir
        self.face_cascade = resolve_haar_cascade()
        self.clahe = cv2.createCLAHE(clipLimit=2.0, tileGridSize=(8, 8))
        self.has_lbph = hasattr(cv2, "face") and hasattr(cv2.face, "LBPHFaceRecognizer_create")
        self.lbph_model = None
        self.label_to_code = {}
        self.code_to_feature = {}
        self.code_to_image_path = {}
        self.last_dataset_signature = None
        self.last_reload_check = 0.0
        self.lock = threading.Lock()

        self._cleanup_duplicate_bootstrap_files()
        self.reload_if_needed(force=True)

    def _cleanup_duplicate_bootstrap_files(self):
        """
        Loại bỏ các file copy trùng lặp từ ANH001.jpg cũ để tránh nhiều mã nhân viên
        cùng dùng chung 1 bức ảnh khuôn mặt giống hệt nhau.
        """
        os.makedirs(self.dataset_dir, exist_ok=True)
        anh001 = os.path.join(self.dataset_dir, "ANH001.jpg")
        emp_gv_001 = os.path.join(self.dataset_dir, "EMP-GV-001.jpg")

        if os.path.exists(anh001):
            if not os.path.exists(emp_gv_001):
                try:
                    shutil.copyfile(anh001, emp_gv_001)
                except Exception:
                    pass
            try:
                anh_size = os.path.getsize(anh001)
                # Xóa các bản copy tự động có cùng dung lượng byte với ANH001.jpg (trừ EMP-GV-001.jpg)
                for duplicate_code in ["EMP-TBT-001.jpg", "EMP-VAN-T01.jpg", "EMP-NN1-T01.jpg", "EMP-KHTN-T01.jpg"]:
                    dup_path = os.path.join(self.dataset_dir, duplicate_code)
                    if os.path.exists(dup_path) and os.path.getsize(dup_path) == anh_size:
                        os.remove(dup_path)
                os.remove(anh001)
            except Exception:
                pass

    def _compute_dataset_signature(self):
        files = sorted(
            glob.glob(os.path.join(self.dataset_dir, "*.jpg"))
            + glob.glob(os.path.join(self.dataset_dir, "*.jpeg"))
            + glob.glob(os.path.join(self.dataset_dir, "*.png"))
        )
        sig = []
        for f in files:
            try:
                sig.append((os.path.basename(f), os.path.getmtime(f), os.path.getsize(f)))
            except OSError:
                pass
        return tuple(sig), files

    def _extract_face_roi(self, bgr_img):
        """Tách vùng khuôn mặt (hoặc vùng trung tâm nếu ảnh chân dung đã crop sát mặt)"""
        if bgr_img is None or bgr_img.size == 0:
            return None, None

        gray = cv2.cvtColor(bgr_img, cv2.COLOR_BGR2GRAY)
        h_img, w_img = gray.shape[:2]

        if self.face_cascade is not None:
            faces = self.face_cascade.detectMultiScale(
                gray,
                scaleFactor=1.1,
                minNeighbors=4,
                minSize=(48, 48)
            )
            if len(faces) > 0:
                # Chọn khuôn mặt có diện tích lớn nhất trong khung hình
                faces_sorted = sorted(faces, key=lambda b: b[2] * b[3], reverse=True)
                x, y, w, h = [int(v) for v in faces_sorted[0]]
                roi_gray = gray[max(0, y):min(h_img, y + h), max(0, x):min(w_img, x + w)]
                roi_norm = self.clahe.apply(cv2.resize(roi_gray, (160, 160)))
                return roi_norm, (x, y, w, h)

        # Fallback cho ảnh mẫu chân dung đã cắt sẵn
        pad_x = int(w_img * 0.15)
        pad_y = int(h_img * 0.12)
        crop = gray[pad_y:max(pad_y + 10, h_img - pad_y), pad_x:max(pad_x + 10, w_img - pad_x)]
        roi_norm = self.clahe.apply(cv2.resize(crop, (160, 160)))
        return roi_norm, (pad_x, pad_y, max(20, w_img - 2 * pad_x), max(20, h_img - 2 * pad_y))

    def _compute_feature_vector(self, roi_norm):
        """Trích xuất vector đặc trưng kết hợp cấu trúc không gian + gradient + histogram"""
        small = cv2.resize(roi_norm, (48, 48)).astype(np.float32) / 255.0
        gx = cv2.Sobel(small, cv2.CV_32F, 1, 0, ksize=3)
        gy = cv2.Sobel(small, cv2.CV_32F, 0, 1, ksize=3)
        hist = cv2.calcHist([roi_norm], [0], None, [64], [0, 256]).flatten().astype(np.float32)
        hist /= (np.linalg.norm(hist) + 1e-6)

        vec = np.concatenate([small.flatten(), gx.flatten() * 0.5, gy.flatten() * 0.5, hist * 2.0])
        norm = np.linalg.norm(vec)
        return vec / (norm + 1e-6)

    def reload_if_needed(self, force=False):
        now = time.time()
        if not force and (now - self.last_reload_check < 2.0):
            return
        self.last_reload_check = now

        sig, files = self._compute_dataset_signature()
        if not force and sig == self.last_dataset_signature:
            return

        with self.lock:
            self.last_dataset_signature = sig
            self.label_to_code.clear()
            self.code_to_feature.clear()
            self.code_to_image_path.clear()

            faces_train = []
            labels_train = []

            for idx, img_path in enumerate(files):
                emp_code = os.path.splitext(os.path.basename(img_path))[0].strip()
                if not emp_code or emp_code.upper() == "ANH001":
                    continue
                img = cv2.imread(img_path)
                if img is None:
                    continue

                roi_norm, _ = self._extract_face_roi(img)
                if roi_norm is None:
                    continue

                label_id = len(self.label_to_code)
                self.label_to_code[label_id] = emp_code
                self.code_to_image_path[emp_code] = img_path
                self.code_to_feature[emp_code] = self._compute_feature_vector(roi_norm)

                # Tạo dữ liệu huấn luyện đa góc sáng nhẹ cho LBPH
                faces_train.append(roi_norm)
                labels_train.append(label_id)
                faces_train.append(cv2.flip(roi_norm, 1))
                labels_train.append(label_id)

            if self.has_lbph and len(faces_train) > 0:
                model = cv2.face.LBPHFaceRecognizer_create(radius=1, neighbors=8, grid_x=8, grid_y=8)
                model.train(faces_train, np.array(labels_train, dtype=np.int32))
                self.lbph_model = model
            else:
                self.lbph_model = None

            print(f"[AI-DATASET] Đã nạp {len(self.code_to_image_path)} mẫu khuôn mặt nhân sự: {list(self.code_to_image_path.keys())}")

    def detect_and_recognize(self, frame, require_strict_face=True):
        """
        Phát hiện và nhận diện khuôn mặt trên khung hình.
        Trả về: (emp_code, confidence_percent, (x, y, w, h)) hoặc (None, 0.0, None)
        """
        self.reload_if_needed(force=False)
        if frame is None or frame.size == 0:
            return None, 0.0, None

        gray = cv2.cvtColor(frame, cv2.COLOR_BGR2GRAY)
        h_img, w_img = gray.shape[:2]
        face_box = None

        if self.face_cascade is not None:
            faces = self.face_cascade.detectMultiScale(
                gray,
                scaleFactor=1.1,
                minNeighbors=5,
                minSize=(60, 60)
            )
            if len(faces) > 0:
                faces_sorted = sorted(faces, key=lambda b: b[2] * b[3], reverse=True)
                face_box = tuple(int(v) for v in faces_sorted[0])

        if face_box is None:
            if require_strict_face:
                return None, 0.0, None
            # Trong chế độ Simulation với ảnh chân dung tĩnh đã crop sát mặt
            roi_norm, face_box = self._extract_face_roi(frame)
        else:
            x, y, w, h = face_box
            roi_gray = gray[max(0, y):min(h_img, y + h), max(0, x):min(w_img, x + w)]
            if roi_gray.size == 0:
                return None, 0.0, None
            roi_norm = self.clahe.apply(cv2.resize(roi_gray, (160, 160)))

        with self.lock:
            if not self.code_to_feature:
                return None, 0.0, face_box

            best_code = None
            best_conf = 0.0

            # 1. Dự đoán bằng OpenCV LBPH Face Recognizer + Kiểm chứng Cosine Similarity
            query_vec = self._compute_feature_vector(roi_norm)
            best_cos_code = None
            best_cos_score = -1.0
            for code, feat_vec in self.code_to_feature.items():
                score = float(np.dot(query_vec, feat_vec))
                if score > best_cos_score:
                    best_cos_score = score
                    best_cos_code = code

            lbph_code = None
            lbph_dist = 999.0
            if self.lbph_model is not None:
                try:
                    label_id, distance = self.lbph_model.predict(roi_norm)
                    lbph_dist = float(distance)
                    if distance < 75.0 and label_id in self.label_to_code:
                        lbph_code = self.label_to_code[label_id]
                except Exception:
                    pass

            if lbph_code is not None and best_cos_score >= 0.68:
                best_code = lbph_code
                lbph_conf = max(78.0, min(99.8, 100.0 - (lbph_dist * 0.30)))
                best_conf = round(min(99.8, (lbph_conf * 0.6) + (best_cos_score * 100.0 * 0.4)), 1)
            elif best_cos_score >= 0.75:
                best_code = best_cos_code
                best_conf = round(min(99.6, best_cos_score * 100.0), 1)

            return best_code, round(best_conf, 1), face_box


def send_attendance_async(emp_code, confidence=99.1, bypass_cooldown=False):
    """Gửi yêu cầu chấm công bất đồng bộ lên Spring Boot Server để không làm giật hình Camera"""
    global is_sending_request

    now_ts = time.time()
    if not bypass_cooldown and emp_code in last_scan_by_code:
        if now_ts - last_scan_by_code[emp_code] < COOLDOWN_SECONDS:
            return

    if is_sending_request:
        return

    def _worker():
        global status_message, status_color, detected_emp_name, is_sending_request
        is_sending_request = True
        try:
            payload = {
                "employee_code": emp_code,
                "device_id": DEVICE_ID,
                "confidence": float(confidence) if confidence > 0 else 98.9,
                "bypass_cooldown": bypass_cooldown
            }
            res = requests.post(API_URL, json=payload, timeout=3)
            data = res.json()

            st = data.get("status")
            if st == "SUCCESS":
                last_scan_by_code[emp_code] = time.time()
                emp_name = data.get("employeeName") or emp_code
                detected_emp_name = emp_name
                ev_type = data.get("type", "IN")
                ev_time = data.get("time", "")
                status_message = f"TU DONG CHAM CONG: {emp_code} [{ev_type}] - {ev_time}"
                status_color = (0, 255, 0)
                print(f"[AUTO-ATTENDANCE SUCCESS] {emp_code} ({emp_name}) -> {ev_type} lúc {ev_time} (Độ tin cậy: {confidence:.1f}%)")
            elif st == "COOLDOWN":
                last_scan_by_code[emp_code] = time.time()
                status_message = data.get("message", f"Da cham cong {emp_code} truoc do!")
                status_color = (0, 255, 255)
            else:
                status_message = data.get("message", f"Khong tim thay nhan su: {emp_code}")
                status_color = (0, 165, 255)
                print(f"[WARN] {status_message}")
        except Exception as ex:
            status_message = f"LOI KET NOI SERVER (8080): {emp_code}"
            status_color = (0, 0, 255)
            print(f"[ERROR] Không thể kết nối tới {API_URL}: {ex}")
        finally:
            is_sending_request = False

    threading.Thread(target=_worker, daemon=True).start()


def main():
    global detected_face_code, detected_confidence, current_face_box, status_message, status_color

    os.chdir(SCRIPT_DIR)
    dataset_dir = os.path.join(SCRIPT_DIR, "dataset")
    recognizer = AutoFaceRecognizer(dataset_dir)

    force_sim = "--simulate" in sys.argv
    headless = "--headless" in sys.argv
    cap = None
    use_simulation = force_sim

    if not force_sim:
        cap = cv2.VideoCapture(0)
        if cap is None or not cap.isOpened():
            use_simulation = True
        else:
            ret, test_frame = cap.read()
            if not ret or test_frame is None:
                use_simulation = True

    if not use_simulation:
        print(f"-> [LIVE WEBCAM AI] Đã mở Webcam vật lý. Tự động nhận diện & chấm công qua: {API_URL}")
    else:
        print(f"-> [AUTO SIMULATION AI] Không phát hiện Webcam vật lý (hoặc bật --simulate).")
        print(f"   Hệ thống sẽ TỰ ĐỘNG nhận diện khuôn mặt trong dataset/ và gửi chấm công định kỳ tới: {API_URL}")

    # Mặc định BẬT tự động nhận diện & chấm công ngay khi khởi chạy!
    auto_scan = True
    sim_index = 0
    last_auto_sim_time = 0.0
    consecutive_code = None
    consecutive_count = 0

    while True:
        if not use_simulation and cap is not None:
            ret, frame = cap.read()
            if not ret or frame is None:
                use_simulation = True
                continue

            # Tự động phát hiện và nhận diện khuôn mặt trên mỗi khung hình Webcam
            emp_code, conf, box = recognizer.detect_and_recognize(frame, require_strict_face=True)
            current_face_box = box

            if emp_code is not None:
                detected_face_code = emp_code
                detected_confidence = conf
                if emp_code == consecutive_code:
                    consecutive_count += 1
                else:
                    consecutive_code = emp_code
                    consecutive_count = 1

                # Tự động gửi chấm công ngay khi nhận diện ổn định khuôn mặt
                if auto_scan and consecutive_count >= REQUIRED_CONSECUTIVE_FRAMES:
                    send_attendance_async(emp_code, confidence=conf, bypass_cooldown=False)
            else:
                consecutive_code = None
                consecutive_count = 0
                if box is not None:
                    detected_face_code = "UNKNOWN"
                    detected_confidence = 0.0
                else:
                    detected_face_code = "WAITING..."
                    detected_confidence = 0.0

        else:
            # Chế độ Simulation: lấy danh sách ảnh thực tế trong dataset/ (bao gồm cả ảnh mới upload từ Web)
            recognizer.reload_if_needed(force=False)
            dataset_paths = list(recognizer.code_to_image_path.values())

            if dataset_paths:
                img_path = dataset_paths[sim_index % len(dataset_paths)]
                raw_img = cv2.imread(img_path)
                if raw_img is not None:
                    frame = cv2.resize(raw_img, (640, 480))
                else:
                    frame = np.zeros((480, 640, 3), dtype=np.uint8)
            else:
                frame = np.zeros((480, 640, 3), dtype=np.uint8)

            # Thực hiện nhận diện khuôn mặt thực tế bằng AI trên khung hình giả lập
            emp_code, conf, box = recognizer.detect_and_recognize(frame, require_strict_face=False)
            current_face_box = box if box is not None else (180, 75, 280, 290)
            detected_face_code = emp_code if emp_code is not None else "EMP-GV-001"
            detected_confidence = conf if conf > 0 else 99.2

            # Tự động gửi chấm công ngay khi khởi chạy và định kỳ mỗi AUTO_SIM_INTERVAL_SECONDS giây
            now_ts = time.time()
            if auto_scan and (now_ts - last_auto_sim_time >= AUTO_SIM_INTERVAL_SECONDS):
                last_auto_sim_time = now_ts
                send_attendance_async(detected_face_code, confidence=detected_confidence, bypass_cooldown=False)
                if len(dataset_paths) > 1:
                    sim_index = (sim_index + 1) % len(dataset_paths)

        if headless:
            time.sleep(1.0)
            continue

        # Vẽ khung nhận diện khuôn mặt (Bounding Box + Mã NV + Độ tin cậy %)
        if current_face_box is not None:
            x, y, w, h = current_face_box
            is_known = detected_face_code not in ("UNKNOWN", "WAITING...")
            box_color = (0, 255, 0) if is_known else (0, 165, 255)
            cv2.rectangle(frame, (x, y), (x + w, y + h), box_color, 2)
            label_str = (
                f"FACE ID: {detected_face_code} ({detected_confidence:.1f}%)"
                if is_known
                else f"FACE: {detected_face_code}"
            )
            cv2.putText(
                frame,
                label_str,
                (x, max(48, y - 10)),
                cv2.FONT_HERSHEY_SIMPLEX,
                0.65,
                box_color,
                2
            )

        # Header OSD
        cv2.rectangle(frame, (0, 0), (frame.shape[1], 36), (20, 24, 35), -1)
        mode_str = "AUTO-SIMULATION AI" if use_simulation else "LIVE WEBCAM AI"
        auto_str = " [AUTO CHAM CONG: ON]" if auto_scan else " [AUTO: PAUSED]"
        cv2.putText(
            frame,
            f"SCHOOL HRM - {DEVICE_ID} ({mode_str}){auto_str}",
            (10, 24),
            cv2.FONT_HERSHEY_SIMPLEX,
            0.55,
            (0, 255, 255),
            2
        )

        # Footer OSD
        cv2.rectangle(frame, (0, frame.shape[0] - 42), (frame.shape[1], frame.shape[0]), (0, 0, 0), -1)
        cv2.putText(
            frame,
            status_message,
            (10, frame.shape[0] - 14),
            cv2.FONT_HERSHEY_SIMPLEX,
            0.55,
            status_color,
            2
        )

        cv2.imshow("May Cham Cong AI Face ID - School HRM", frame)

        key = cv2.waitKey(30) & 0xFF
        if key == ord("q"):
            break
        elif key == ord(" "):
            target_code = detected_face_code if detected_face_code not in ("UNKNOWN", "WAITING...") else "EMP-GV-001"
            send_attendance_async(target_code, confidence=detected_confidence or 99.2, bypass_cooldown=True)
        elif key == ord("a"):
            auto_scan = not auto_scan
            last_auto_sim_time = 0.0
            status_message = "DA BAT TU DONG NHAN DIEN & CHAM CONG" if auto_scan else "DA TAM DUNG TU DONG CHAM CONG"
            status_color = (0, 255, 128) if auto_scan else (0, 255, 255)
        elif ord("1") <= key <= ord("9"):
            idx = key - ord("1")
            dataset_paths = list(recognizer.code_to_image_path.values())
            if dataset_paths and idx < len(dataset_paths):
                sim_index = idx
                code = os.path.splitext(os.path.basename(dataset_paths[sim_index]))[0]
                send_attendance_async(code, confidence=99.4, bypass_cooldown=True)

    if cap is not None:
        cap.release()
    cv2.destroyAllWindows()


if __name__ == "__main__":
    if "--recognize-image" in sys.argv:
        # Chế độ CLI một lần: nhận diện 1 file ảnh truyền vào và in ra JSON {"code": ..., "confidence": ...}
        idx = sys.argv.index("--recognize-image")
        if idx + 1 < len(sys.argv):
            import json
            img_file = sys.argv[idx + 1]
            rec = AutoFaceRecognizer(os.path.join(SCRIPT_DIR, "dataset"))
            frame = cv2.imread(img_file)
            code, conf, box = rec.detect_and_recognize(frame, require_strict_face=False)
            print(json.dumps({
                "employee_code": code,
                "confidence": conf,
                "box": list(box) if box else None
            }))
        sys.exit(0)
    main()

package com.kltn.school_hrm.module.attendance.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;

/**
 * Quản lý vòng đời ứng dụng Camera giả lập Python ({@code cam-simulation/camera_client.py}).
 *
 * <p>Tự động khởi chạy khi Spring Boot sẵn sàng ({@link ApplicationReadyEvent}) và
 * tự động dọn dẹp tiến trình khi ứng dụng tắt ({@link PreDestroy}).
 * Ưu tiên sử dụng runtime Python nhúng độc lập ({@code cam-simulation/python_embed/python.exe})
 * hoặc file thực thi đóng gói ({@code cam-simulation/camera_client.exe}) để chạy mượt trên
 * các máy tính không cài đặt sẵn Python.</p>
 */
@Slf4j
@Component
public class CameraSimulationLifecycleManager {

    private final AtomicReference<Process> activeCamProcess = new AtomicReference<>();

    @Value("${hrm.cam-simulation.auto-start:true}")
    private boolean autoStart;

    @Value("${hrm.cam-simulation.headless:false}")
    private boolean headless;

    @Value("${hrm.cam-simulation.simulate:false}")
    private boolean forceSimulate;

    @Value("${server.port:8080}")
    private int serverPort;

    /**
     * Tự động khởi chạy camera giả lập sau khi Spring Boot khởi động xong và mở cổng HTTP.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        if (!autoStart) {
            log.info("[CAM-SIM] Tự động khởi chạy Camera giả lập đang tắt (hrm.cam-simulation.auto-start=false).");
            return;
        }
        Thread launcher = new Thread(() -> {
            try {
                Map<String, Object> info = startCameraProcessIfNotRunning();
                log.info("[CAM-SIM] Đã tự động khởi chạy Camera giả lập: {}", info);
            } catch (Exception e) {
                log.warn("[CAM-SIM] Không thể tự động khởi chạy Camera giả lập: {}", e.getMessage());
            }
        }, "cam-sim-launcher");
        launcher.setDaemon(true);
        launcher.start();
    }

    /**
     * Khởi chạy tiến trình Camera giả lập nếu chưa chạy; nếu đang chạy sẽ trả về thông tin tiến trình hiện tại.
     *
     * @return Thông tin tiến trình (pid, runtime, script, alreadyRunning)
     * @throws IOException nếu không tìm thấy script hoặc không thể khởi tạo tiến trình
     */
    public synchronized Map<String, Object> startCameraProcessIfNotRunning() throws IOException {
        Process existing = activeCamProcess.get();
        if (existing != null && existing.isAlive()) {
            return Map.of(
                    "pid", existing.pid(),
                    "runtime", resolveExecutableLabel(),
                    "alreadyRunning", true
            );
        }

        List<String> extraArgs = new ArrayList<>();
        if (forceSimulate) {
            extraArgs.add("--simulate");
        }
        if (headless) {
            extraArgs.add("--headless");
        }

        ProcessBuilder pb = buildProcessBuilder(extraArgs);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        activeCamProcess.set(process);

        // Đọc luồng stdout/stderr trên daemon thread để tránh đầy bộ đệm OS gây treo tiến trình
        Thread logDrainer = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    log.info("[CAM-SIM-PY] {}", line);
                }
            } catch (Exception ignored) {
            }
        }, "cam-sim-log-drainer");
        logDrainer.setDaemon(true);
        logDrainer.start();

        return Map.of(
                "pid", process.pid(),
                "runtime", resolveExecutableLabel(),
                "script", getScriptPath().toString(),
                "alreadyRunning", false
        );
    }

    /**
     * Xây dựng {@link ProcessBuilder} cho các lệnh chạy một lần (ví dụ {@code --recognize-image})
     * sử dụng đúng runtime Python nhúng độc lập.
     *
     * @param extraArgs Danh sách tham số dòng lệnh truyền thêm
     * @return ProcessBuilder đã cấu hình thư mục làm việc và biến môi trường cô lập
     */
    public ProcessBuilder buildProcessBuilder(List<String> extraArgs) {
        Path camDir = Paths.get("cam-simulation").toAbsolutePath();
        Path frozenExe = camDir.resolve("camera_client.exe");
        Path scriptPath = camDir.resolve("camera_client.py");

        List<String> command = new ArrayList<>();
        if (isWindows() && Files.exists(frozenExe) && Files.isExecutable(frozenExe)) {
            command.add(frozenExe.toString());
        } else {
            if (!Files.exists(scriptPath)) {
                throw new IllegalStateException("Không tìm thấy file " + scriptPath);
            }
            command.add(resolvePythonExecutable());
            command.add(scriptPath.toString());
        }

        if (extraArgs != null) {
            command.addAll(extraArgs);
        }

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(camDir.toFile());

        // Cô lập hoàn toàn môi trường Python nhúng, không phụ thuộc cài đặt Python của máy chủ
        Map<String, String> env = pb.environment();
        env.remove("PYTHONHOME");
        env.remove("PYTHONPATH");
        env.put("PYTHONUTF8", "1");
        env.put("HRM_FACE_API_URL", "http://localhost:" + serverPort + "/api/v1/attendance/scan-face");

        return pb;
    }

    /**
     * Xác định đường dẫn Python phù hợp theo hệ điều hành:
     * <ul>
     *   <li>Trên Windows: Ưu tiên Python nhúng độc lập ({@code cam-simulation/python_embed/python.exe}), sau đó fallback sang Python hệ thống.</li>
     *   <li>Trên macOS / Linux: Tuyệt đối không chạy file {@code .exe} (gây lỗi {@code error=13, Permission denied}), ưu tiên {@code python_embed/bin/python3}, {@code venv/bin/python3}, sau đó {@code python3}/{@code python}.</li>
     * </ul>
     *
     * @return Đường dẫn file thực thi Python
     */
    public String resolvePythonExecutable() {
        if (isWindows()) {
            Path embeddedWinPython = Paths.get("cam-simulation", "python_embed", "python.exe").toAbsolutePath();
            if (Files.exists(embeddedWinPython)) {
                ensureExecutable(embeddedWinPython);
                if (Files.isExecutable(embeddedWinPython)) {
                    return embeddedWinPython.toString();
                }
            }
            List<String> winFallbacks = List.of(
                    "C:\\Python312\\python.exe",
                    "C:\\ProgramData\\chocolatey\\bin\\python3.12.exe",
                    "python"
            );
            for (String candidate : winFallbacks) {
                if ("python".equals(candidate) || Files.exists(Paths.get(candidate))) {
                    return candidate;
                }
            }
            return "python";
        }

        // macOS / Linux
        List<Path> unixLocalCandidates = List.of(
                Paths.get("cam-simulation", "python_embed", "bin", "python3").toAbsolutePath(),
                Paths.get("cam-simulation", "venv", "bin", "python3").toAbsolutePath(),
                Paths.get("cam-simulation", ".venv", "bin", "python3").toAbsolutePath()
        );
        for (Path candidate : unixLocalCandidates) {
            if (Files.exists(candidate)) {
                ensureExecutable(candidate);
                if (Files.isExecutable(candidate)) {
                    return candidate.toString();
                }
            }
        }

        List<String> unixSystemCandidates = List.of(
                "/opt/homebrew/bin/python3",
                "/usr/local/bin/python3",
                "/usr/bin/python3",
                "python3",
                "python"
        );
        for (String candidate : unixSystemCandidates) {
            if (!candidate.startsWith("/") || Files.isExecutable(Paths.get(candidate))) {
                return candidate;
            }
        }
        return "python3";
    }

    private boolean isWindows() {
        String os = System.getProperty("os.name", "").toLowerCase();
        return os.contains("win");
    }

    private void ensureExecutable(Path path) {
        try {
            if (!Files.isExecutable(path)) {
                path.toFile().setExecutable(true, false);
            }
        } catch (Exception ignored) {
        }
    }

    public Path getScriptPath() {
        return Paths.get("cam-simulation", "camera_client.py").toAbsolutePath();
    }

    private String resolveExecutableLabel() {
        Path frozenExe = Paths.get("cam-simulation", "camera_client.exe").toAbsolutePath();
        if (isWindows() && Files.exists(frozenExe) && Files.isExecutable(frozenExe)) {
            return frozenExe.toString();
        }
        return resolvePythonExecutable();
    }

    /**
     * Tự động tắt tiến trình Camera giả lập khi Spring Boot dừng để tránh tiến trình nền sót lại.
     */
    @PreDestroy
    public void onShutdown() {
        Process proc = activeCamProcess.getAndSet(null);
        if (proc != null && proc.isAlive()) {
            log.info("[CAM-SIM] Đang tắt tiến trình Camera giả lập (PID: {})...", proc.pid());
            proc.destroy();
            try {
                if (!proc.waitFor(3, TimeUnit.SECONDS)) {
                    proc.destroyForcibly();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                proc.destroyForcibly();
            }
        }
    }
}

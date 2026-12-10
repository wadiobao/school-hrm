package com.kltn.school_hrm.module.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;

import com.kltn.school_hrm.module.core.entity.Position;
import com.kltn.school_hrm.module.core.repository.PositionRepository;
import com.kltn.school_hrm.module.employee.dto.request.ContractRequest;
import com.kltn.school_hrm.module.employee.dto.response.ContractResponse;
import com.kltn.school_hrm.module.employee.entity.Contract;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.module.employee.repository.ContractRepository;
import com.kltn.school_hrm.module.employee.repository.EmployeeRepository;
import com.kltn.school_hrm.module.employee.repository.SalaryHistoryRepository;
import com.kltn.school_hrm.module.employee.service.ContractService;
import com.kltn.school_hrm.module.employee.service.implement.ContractServiceImpl;
import com.kltn.school_hrm.shared.enums.Enums.ContractStatus;
import com.kltn.school_hrm.shared.enums.Enums.ContractType;
import com.kltn.school_hrm.shared.enums.Enums.Currency;
import com.kltn.school_hrm.shared.enums.Enums.EmployeeStatus;
import com.kltn.school_hrm.shared.exception.custom.BusinessException;

@ExtendWith(MockitoExtension.class)
class ContractImageRequirementTest {

    private static final Long TEST_CONTRACT_ID = 999888777L;
    private static final byte[] SAMPLE_PNG_BYTES = new byte[] {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };
    private static final byte[] SAMPLE_JPEG_BYTES = new byte[] {
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0,
            0x00, 0x10, 0x4A, 0x46, 0x49, 0x46
    };

    @Mock
    private ContractRepository contractRepository;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private PositionRepository positionRepository;
    @Mock
    private SalaryHistoryRepository salaryHistoryRepository;

    @InjectMocks
    private ContractServiceImpl contractService;

    private Employee sampleEmployee;
    private Position samplePosition;

    @BeforeEach
    void setUp() {
        sampleEmployee = Employee.builder()
                .id(10L)
                .employeeCode("NV010")
                .fullName("Nguyễn Văn A")
                .email("nva@school.edu.vn")
                .status(EmployeeStatus.WORKING)
                .build();

        samplePosition = Position.builder()
                .id(2L)
                .name("Giáo viên Toán")
                .build();
    }

    @AfterEach
    void cleanUpUploadedFiles() throws IOException {
        Path baseDir = Paths.get("uploads", "contracts").toAbsolutePath().normalize();
        for (String ext : List.of("jpg", "png", "webp")) {
            Files.deleteIfExists(baseDir.resolve("contract_" + TEST_CONTRACT_ID + "." + ext));
        }
    }

    @Test
    @DisplayName("Tạo hợp đồng thiếu ảnh phải báo lỗi BusinessException và không lưu DB")
    void createContract_withoutImage_shouldThrowBusinessException() {
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(sampleEmployee));
        when(positionRepository.findById(2L)).thenReturn(Optional.of(samplePosition));

        ContractRequest req = buildValidRequest(null, null);

        assertThatThrownBy(() -> contractService.createContract(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Bắt buộc phải tải lên ảnh hợp đồng");

        verify(contractRepository, never()).save(any(Contract.class));
    }

    @Test
    @DisplayName("Tạo hợp đồng với file không phải ảnh hợp lệ phải báo lỗi BusinessException")
    void createContract_withUnsupportedFileFormat_shouldThrowBusinessException() {
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(sampleEmployee));
        when(positionRepository.findById(2L)).thenReturn(Optional.of(samplePosition));

        String fakePdfBase64 = "data:application/pdf;base64,"
                + Base64.getEncoder().encodeToString("%PDF-1.7 sample".getBytes());
        ContractRequest req = buildValidRequest(fakePdfBase64, "hopdong.pdf");

        assertThatThrownBy(() -> contractService.createContract(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("JPG, PNG hoặc WEBP");

        verify(contractRepository, never()).save(any(Contract.class));
    }

    @Test
    @DisplayName("Tạo hợp đồng kèm ảnh PNG hợp lệ phải lưu file, gán URL và đọc lại đúng bytes")
    void createContract_withValidPngImage_shouldPersistAndServeImage() {
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(sampleEmployee));
        when(positionRepository.findById(2L)).thenReturn(Optional.of(samplePosition));
        when(contractRepository.existsByContractNumber("HD-2026-001")).thenReturn(false);
        when(contractRepository.findByEmployeeIdAndStatus(10L, ContractStatus.ACTIVE)).thenReturn(List.of());
        when(contractRepository.save(any(Contract.class))).thenAnswer(inv -> {
            Contract c = inv.getArgument(0);
            if (c.getId() == null) {
                c.setId(TEST_CONTRACT_ID);
            }
            return c;
        });

        String pngDataUrl = "data:image/png;base64," + Base64.getEncoder().encodeToString(SAMPLE_PNG_BYTES);
        ContractRequest req = buildValidRequest(pngDataUrl, "hopdong-scan.png");

        ContractResponse response = contractService.createContract(req);

        assertThat(response.getId()).isEqualTo(TEST_CONTRACT_ID);
        assertThat(response.getContractImageUrl()).isEqualTo("/api/v1/contracts/" + TEST_CONTRACT_ID + "/image");

        Contract persisted = Contract.builder()
                .id(TEST_CONTRACT_ID)
                .contractNumber("HD-2026-001")
                .employee(sampleEmployee)
                .position(samplePosition)
                .contractImageUrl(response.getContractImageUrl())
                .build();
        when(contractRepository.findById(TEST_CONTRACT_ID)).thenReturn(Optional.of(persisted));

        ContractService.ContractImageData imageData = contractService.getContractImage(TEST_CONTRACT_ID);
        assertThat(imageData.mediaType()).isEqualTo(MediaType.IMAGE_PNG);
        assertThat(imageData.bytes()).isEqualTo(SAMPLE_PNG_BYTES);
    }

    @Test
    @DisplayName("Cập nhật ảnh hợp đồng qua multipart phải ghi đè ảnh cũ bằng định dạng mới")
    void uploadContractImage_shouldReplaceExistingImage() {
        Contract existing = Contract.builder()
                .id(TEST_CONTRACT_ID)
                .contractNumber("HD-2026-002")
                .employee(sampleEmployee)
                .position(samplePosition)
                .type(ContractType.FIXED_TERM)
                .status(ContractStatus.ACTIVE)
                .startDate(LocalDate.of(2026, 1, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .grossSalary(new BigDecimal("15000000"))
                .currency(Currency.VND)
                .build();
        when(contractRepository.findById(TEST_CONTRACT_ID)).thenReturn(Optional.of(existing));
        when(contractRepository.save(any(Contract.class))).thenAnswer(inv -> inv.getArgument(0));

        contractService.uploadContractImage(TEST_CONTRACT_ID, SAMPLE_PNG_BYTES, "image/png");
        ContractResponse updated = contractService.uploadContractImage(TEST_CONTRACT_ID, SAMPLE_JPEG_BYTES, "image/jpeg");

        assertThat(updated.getContractImageUrl()).isEqualTo("/api/v1/contracts/" + TEST_CONTRACT_ID + "/image");

        ContractService.ContractImageData imageData = contractService.getContractImage(TEST_CONTRACT_ID);
        assertThat(imageData.mediaType()).isEqualTo(MediaType.IMAGE_JPEG);
        assertThat(imageData.bytes()).isEqualTo(SAMPLE_JPEG_BYTES);

        Path oldPng = Paths.get("uploads", "contracts", "contract_" + TEST_CONTRACT_ID + ".png").toAbsolutePath().normalize();
        assertThat(Files.exists(oldPng)).isFalse();
    }

    private ContractRequest buildValidRequest(String base64Image, String fileName) {
        return ContractRequest.builder()
                .contractNumber("HD-2026-001")
                .employeeId(10L)
                .positionId(2L)
                .type(ContractType.FIXED_TERM)
                .startDate(LocalDate.of(2026, 1, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .grossSalary(new BigDecimal("15000000"))
                .currency(Currency.VND)
                .contractImageBase64(base64Image)
                .contractImageFileName(fileName)
                .build();
    }
}

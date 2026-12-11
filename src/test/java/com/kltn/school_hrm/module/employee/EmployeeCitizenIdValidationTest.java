package com.kltn.school_hrm.module.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.kltn.school_hrm.module.core.entity.Department;
import com.kltn.school_hrm.module.core.entity.Position;
import com.kltn.school_hrm.module.core.repository.DepartmentRepository;
import com.kltn.school_hrm.module.core.repository.PositionRepository;
import com.kltn.school_hrm.module.core.repository.RoleRepository;
import com.kltn.school_hrm.module.core.repository.UserRepository;
import com.kltn.school_hrm.module.employee.dto.request.EmployeeCreateRequest;
import com.kltn.school_hrm.module.employee.entity.Employee;
import com.kltn.school_hrm.module.employee.repository.EmployeeRepository;
import com.kltn.school_hrm.module.employee.repository.WorkPermitAndVisaRepository;
import com.kltn.school_hrm.module.employee.service.implement.EmployeeServiceImpl;
import com.kltn.school_hrm.module.leave.service.LeaveBalanceService;
import com.kltn.school_hrm.shared.utils.AesEncryptor;

@ExtendWith(MockitoExtension.class)
class EmployeeCitizenIdValidationTest {

    private static final String TEST_HEX_KEY = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    @Mock private EmployeeRepository employeeRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private PositionRepository positionRepository;
    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private WorkPermitAndVisaRepository workPermitAndVisaRepository;
    @Mock private LeaveBalanceService leaveBalanceService;

    private AesEncryptor aesEncryptor;
    private EmployeeServiceImpl employeeService;

    @BeforeEach
    void setUp() {
        aesEncryptor = new AesEncryptor(TEST_HEX_KEY);
        employeeService = new EmployeeServiceImpl(
                employeeRepository, departmentRepository, positionRepository,
                userRepository, roleRepository, passwordEncoder,
                workPermitAndVisaRepository, aesEncryptor, leaveBalanceService);
    }

    @Test
    @DisplayName("CCCD thừa, thiếu hoặc chứa ký tự không phải số phải bị chặn")
    void createEmployee_rejectsInvalidCitizenIdLengthOrChars() {
        for (String badCccd : List.of("11111111112", "1111111111113", "07900000000A", "")) {
            EmployeeCreateRequest req = buildRequest("NV-NEW", "new@school.edu.vn", badCccd);
            assertThatThrownBy(() -> employeeService.createEmployee(req))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("đúng 12 chữ số");
        }
        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    @DisplayName("CCCD trùng lặp bị phát hiện chính xác qua blind index hash và fallback bản ghi cũ")
    void createEmployee_rejectsDuplicateCitizenIdAcrossHashAndLegacyRows() {
        String cccd = "079000000001";
        String expectedHash = aesEncryptor.hashForLookup(cccd);

        // Xác nhận AES-GCM sinh ciphertext khác nhau mỗi lần nhưng hashForLookup tất định
        String c1 = aesEncryptor.encrypt(cccd);
        String c2 = aesEncryptor.encrypt(cccd);
        assertThat(c1).isNotEqualTo(c2);
        assertThat(aesEncryptor.decrypt(c1)).isEqualTo(cccd);
        assertThat(aesEncryptor.decrypt(c2)).isEqualTo(cccd);
        assertThat(aesEncryptor.hashForLookup(cccd)).isEqualTo(expectedHash);

        // Trường hợp 1: Trùng qua citizenIdHash
        when(employeeRepository.existsByEmployeeCode("NV-DUP1")).thenReturn(false);
        when(employeeRepository.existsByEmail("dup1@school.edu.vn")).thenReturn(false);
        when(employeeRepository.existsByCitizenIdHash(expectedHash)).thenReturn(true);

        EmployeeCreateRequest req1 = buildRequest("NV-DUP1", "dup1@school.edu.vn", cccd);
        assertThatThrownBy(() -> employeeService.createEmployee(req1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("đã tồn tại");

        // Trường hợp 2: Bản ghi cũ trong DB chưa có citizenIdHash (null) nhưng giải mã khớp CCCD
        when(employeeRepository.existsByEmployeeCode("NV-DUP2")).thenReturn(false);
        when(employeeRepository.existsByEmail("dup2@school.edu.vn")).thenReturn(false);
        when(employeeRepository.existsByCitizenIdHash(expectedHash)).thenReturn(false);
        when(employeeRepository.findByCitizenIdHashIsNull()).thenReturn(List.of(
                Employee.builder().id(1L).citizenId(cccd).citizenIdHash(null).build()
        ));

        EmployeeCreateRequest req2 = buildRequest("NV-DUP2", "dup2@school.edu.vn", cccd);
        assertThatThrownBy(() -> employeeService.createEmployee(req2))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("đã tồn tại");

        verify(employeeRepository, never()).save(any(Employee.class));
    }

    private EmployeeCreateRequest buildRequest(String code, String email, String cccd) {
        EmployeeCreateRequest req = new EmployeeCreateRequest();
        req.setEmployeeCode(code);
        req.setFullName("Nguyễn Văn Test");
        req.setEmail(email);
        req.setCitizenId(cccd);
        req.setDepartmentId(1L);
        req.setPositionId(1L);
        return req;
    }
}

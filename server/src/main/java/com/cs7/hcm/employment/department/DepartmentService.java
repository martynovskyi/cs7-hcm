package com.cs7.hcm.employment.department;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.shared.ActiveStatus;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class DepartmentService {

    private static final Logger log = LoggerFactory.getLogger(DepartmentService.class);

    private final DepartmentRepository departments;

    DepartmentService(DepartmentRepository departments) {
        this.departments = departments;
    }

    @Transactional(readOnly = true)
    List<DepartmentResponses.Summary> list() {
        return departments.findAllByOrderByName().stream().map(DepartmentResponses.Summary::of).toList();
    }

    DepartmentResponses.Summary create(DepartmentRequests.Save input, int createdBy) {
        requireNameFree(input.name(), null);
        Department department = departments.save(new Department(input.name(), input.shortName(), createdBy));
        logChange("Department created", department.getId(), createdBy);
        return DepartmentResponses.Summary.of(department);
    }

    DepartmentResponses.Summary update(int id, DepartmentRequests.Save input, int updatedBy) {
        Department department = require(id);
        requireNameFree(input.name(), id);
        department.rename(input.name(), input.shortName(), updatedBy);
        logChange("Department updated", id, updatedBy);
        return DepartmentResponses.Summary.of(department);
    }

    DepartmentResponses.Summary updateStatus(int id, ActiveStatus status, int updatedBy) {
        Department department = require(id);
        department.changeStatus(status, updatedBy);
        log.atInfo()
                .addKeyValue("departmentId", id)
                .addKeyValue("status", status.value())
                .addKeyValue("changedBy", updatedBy)
                .log("Department status changed");
        return DepartmentResponses.Summary.of(department);
    }

    /** Only for departments that no employment has; others can be made inactive. */
    void delete(int id, int deletedBy) {
        departments.delete(require(id));
        try {
            departments.flush();
        } catch (DataIntegrityViolationException e) {
            throw new AppException(HttpStatus.CONFLICT, ErrorCode.DEPARTMENT_IN_USE);
        }
        logChange("Department deleted", id, deletedBy);
    }

    public Department require(int id) {
        return departments.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, ErrorCode.DEPARTMENT_NOT_FOUND));
    }

    private static void logChange(String message, int departmentId, int changedBy) {
        log.atInfo().addKeyValue("departmentId", departmentId).addKeyValue("changedBy", changedBy).log(message);
    }

    private void requireNameFree(String name, Integer ownId) {
        departments.findByNameIgnoreCase(name).filter(t -> !t.getId().equals(ownId)).ifPresent(t -> {
            throw new AppException(HttpStatus.CONFLICT, ErrorCode.DEPARTMENT_NAME_EXISTS);
        });
    }
}

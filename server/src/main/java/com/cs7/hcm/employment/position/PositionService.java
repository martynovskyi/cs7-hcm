package com.cs7.hcm.employment.position;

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
public class PositionService {

    private static final Logger log = LoggerFactory.getLogger(PositionService.class);

    private final PositionRepository positions;

    PositionService(PositionRepository positions) {
        this.positions = positions;
    }

    @Transactional(readOnly = true)
    List<PositionResponses.Summary> list() {
        return positions.findAllByOrderByName().stream().map(PositionResponses.Summary::of).toList();
    }

    PositionResponses.Summary create(PositionRequests.Save input, int createdBy) {
        requireNameFree(input.name(), null);
        Position position = positions.save(new Position(input.name(), createdBy));
        logChange("Position created", position.getId(), createdBy);
        return PositionResponses.Summary.of(position);
    }

    PositionResponses.Summary update(int id, PositionRequests.Save input, int updatedBy) {
        Position position = require(id);
        requireNameFree(input.name(), id);
        position.rename(input.name(), updatedBy);
        logChange("Position updated", id, updatedBy);
        return PositionResponses.Summary.of(position);
    }

    PositionResponses.Summary updateStatus(int id, ActiveStatus status, int updatedBy) {
        Position position = require(id);
        position.changeStatus(status, updatedBy);
        log.atInfo()
                .addKeyValue("positionId", id)
                .addKeyValue("status", status.value())
                .addKeyValue("changedBy", updatedBy)
                .log("Position status changed");
        return PositionResponses.Summary.of(position);
    }

    /** Only for positions that no employment has; others can be made inactive. */
    void delete(int id, int deletedBy) {
        positions.delete(require(id));
        try {
            positions.flush();
        } catch (DataIntegrityViolationException e) {
            throw new AppException(HttpStatus.CONFLICT, ErrorCode.POSITION_IN_USE);
        }
        logChange("Position deleted", id, deletedBy);
    }

    public Position require(int id) {
        return positions.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, ErrorCode.POSITION_NOT_FOUND));
    }

    private static void logChange(String message, int positionId, int changedBy) {
        log.atInfo().addKeyValue("positionId", positionId).addKeyValue("changedBy", changedBy).log(message);
    }

    private void requireNameFree(String name, Integer ownId) {
        positions.findByNameIgnoreCase(name).filter(t -> !t.getId().equals(ownId)).ifPresent(t -> {
            throw new AppException(HttpStatus.CONFLICT, ErrorCode.POSITION_NAME_EXISTS);
        });
    }
}

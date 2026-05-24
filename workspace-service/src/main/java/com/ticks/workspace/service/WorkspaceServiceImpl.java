package com.ticks.workspace.service;

import com.ticks.workspace.dto.request.WorkspaceRequestDto;
import com.ticks.workspace.dto.request.WorkspaceUpdateRequestDto;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.entity.Workspace;
import com.ticks.workspace.exception.UnauthorizedWorkspaceException;
import com.ticks.workspace.exception.WorkspaceAlreadyExistsException;
import com.ticks.workspace.exception.WorkspaceNotFoundException;
import com.ticks.workspace.mapper.WorkspaceMapper;
import com.ticks.workspace.repository.WorkspaceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class WorkspaceServiceImpl implements WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMapper workspaceMapper;

    public WorkspaceServiceImpl(WorkspaceRepository workspaceRepository,
                                WorkspaceMapper workspaceMapper) {
        this.workspaceRepository = workspaceRepository;
        this.workspaceMapper = workspaceMapper;
    }

    @Transactional
    @Override
    public WorkspaceResponseDto create(WorkspaceRequestDto dto, UUID userId) {
        String slug = generateSlug(dto.getName());

        if (workspaceRepository.existsBySlugAndCreatedBy(slug, userId)) {
            throw new WorkspaceAlreadyExistsException(
                    "Ya tienes un workspace con el nombre: " + dto.getName()
            );
        }

        Workspace workspace = new Workspace();
        workspace.setName(dto.getName());
        workspace.setIcon(dto.getIcon());
        workspace.setSlug(slug);
        workspace.setInviteCode(generateUniqueInviteCode());
        workspace.setCreatedBy(userId);

        return workspaceMapper.toResponse(workspaceRepository.save(workspace));
    }

    @Transactional(readOnly = true)
    @Override
    public List<WorkspaceResponseDto> findAllByUser(UUID userId) {
        return workspaceRepository.findAllActiveByUser(userId)
                .stream()
                .map(workspaceMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public WorkspaceResponseDto findById(UUID id, UUID userId) {
        Workspace workspace = workspaceRepository.findActiveById(id)
                .orElseThrow(() -> new WorkspaceNotFoundException(
                        "Workspace no encontrado"
                ));

        boolean esMiembro = workspace.getMembers().stream()
                .anyMatch(m -> m.getUserId().equals(userId) && m.getIsActive());

        if (!workspace.getCreatedBy().equals(userId) && !esMiembro) {
            throw new UnauthorizedWorkspaceException(
                    "No tienes acceso a este workspace"
            );
        }

        return workspaceMapper.toResponse(workspace);
    }

    @Transactional
    @Override
    public WorkspaceResponseDto update(UUID id, WorkspaceUpdateRequestDto dto, UUID userId) {
        Workspace workspace = workspaceRepository.findActiveById(id)
                .orElseThrow(() -> new WorkspaceNotFoundException(
                        "Workspace no encontrado"
                ));

        if (!workspace.getCreatedBy().equals(userId)) {
            throw new UnauthorizedWorkspaceException(
                    "Solo el creador puede editar este workspace"
            );
        }

        if (dto.getName() != null && !dto.getName().isBlank()) {
            String nuevoSlug = generateSlug(dto.getName());
            if (!nuevoSlug.equals(workspace.getSlug()) &&
                    workspaceRepository.existsBySlugAndCreatedBy(nuevoSlug, userId)) {
                throw new WorkspaceAlreadyExistsException(
                        "Ya tienes un workspace con el nombre: " + dto.getName()
                );
            }
            workspace.setName(dto.getName());
            workspace.setSlug(nuevoSlug);
        }

        if (dto.getIcon() != null) {
            workspace.setIcon(dto.getIcon());
        }

        return workspaceMapper.toResponse(workspaceRepository.save(workspace));
    }

    @Transactional
    @Override
    public void delete(UUID id, UUID userId) {
        Workspace workspace = workspaceRepository.findActiveById(id)
                .orElseThrow(() -> new WorkspaceNotFoundException(
                        "Workspace no encontrado"
                ));

        if (!workspace.getCreatedBy().equals(userId)) {
            throw new UnauthorizedWorkspaceException(
                    "Solo el creador puede eliminar este workspace"
            );
        }

        workspace.setDeletedAt(LocalDateTime.now());
        workspaceRepository.save(workspace);
    }

    private String generateSlug(String name) {
        String normalized = Normalizer.normalize(name, Normalizer.Form.NFD);
        return normalized
                .replaceAll("[\\p{InCombiningDiacriticalMarks}]", "")
                .toLowerCase()
                .trim()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-");
    }

    private String generateUniqueInviteCode() {
        String code;
        do {
            code = UUID.randomUUID().toString()
                    .replace("-", "")
                    .substring(0, 8)
                    .toUpperCase();
        } while (workspaceRepository.existsByInviteCode(code));
        return code;
    }
}
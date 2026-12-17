package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillLookupHelper skillLookupHelper;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillLookupHelper skillLookupHelper) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillLookupHelper = skillLookupHelper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll().stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long id) {
        Project project = findProjectOrThrow(id);
        return ProjectResponseDTO.from(project);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new BadRequestException("Query parameter 'skill' must not be blank.");
        }
        return projectRepository.findByTechStackSkillName(skill.trim()).stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer", "id", developerId);
        }
        return projectRepository.findProjectsByDeveloperId(developerId).stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO dto) {
        Developer owner = findDeveloperOrThrow(dto.getOwnerId());

        if (projectRepository.existsByProjectTitleIgnoreCaseAndOwner_DeveloperId(
                dto.getProjectTitle(), dto.getOwnerId())) {
            throw new DuplicateResourceException(
                    "Owner already has a project with title: " + dto.getProjectTitle()
            );
        }

        Project project = new Project();
        project.setProjectTitle(dto.getProjectTitle());
        project.setDescription(dto.getDescription());
        project.setOwner(owner);
        project.setGithubUrl(dto.getGithubUrl());
        project.setTechStack(skillLookupHelper.resolveSkills(dto.getTechStackIds()));
        project.setMembers(resolveMembers(dto.getMembers(), project));

        Project saved = projectRepository.save(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long id, UpdateProjectRequestDTO dto) {
        Project existing = findProjectOrThrow(id);
        Developer owner = findDeveloperOrThrow(dto.getOwnerId());

        if (projectRepository.existsByProjectTitleIgnoreCaseAndOwner_DeveloperIdAndProjectIdNot(
                dto.getProjectTitle(), dto.getOwnerId(), id)) {
            throw new DuplicateResourceException(
                    "Owner already has another project with title: " + dto.getProjectTitle()
            );
        }

        existing.setProjectTitle(dto.getProjectTitle());
        existing.setDescription(dto.getDescription());
        existing.setOwner(owner);
        existing.setGithubUrl(dto.getGithubUrl());
        existing.setTechStack(skillLookupHelper.resolveSkills(dto.getTechStackIds()));

        // Clear and flush before inserting replacement members so the (developer_id, project_id)
        // unique constraint is not violated by Hibernate insert-before-delete ordering.
        existing.setMembers(List.of());
        projectRepository.flush();
        existing.setMembers(resolveMembers(dto.getMembers(), existing));

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO dto) {
        Project existing = findProjectOrThrow(id);

        String targetTitle = existing.getProjectTitle();
        if (dto.getProjectTitle() != null) {
            if (dto.getProjectTitle().isBlank()) {
                throw new BadRequestException("Project title must not be blank.");
            }
            targetTitle = dto.getProjectTitle();
        }

        Developer targetOwner = existing.getOwner();
        if (dto.getOwnerId() != null) {
            targetOwner = findDeveloperOrThrow(dto.getOwnerId());
        }

        if ((dto.getProjectTitle() != null || dto.getOwnerId() != null)
                && projectRepository.existsByProjectTitleIgnoreCaseAndOwner_DeveloperIdAndProjectIdNot(
                        targetTitle, targetOwner.getDeveloperId(), id)) {
            throw new DuplicateResourceException(
                    "Owner already has another project with title: " + targetTitle
            );
        }

        existing.setProjectTitle(targetTitle);
        existing.setOwner(targetOwner);

        if (dto.getDescription() != null) {
            if (dto.getDescription().isBlank()) {
                throw new BadRequestException("Description must not be blank.");
            }
            existing.setDescription(dto.getDescription());
        }

        if (dto.getGithubUrl() != null) {
            existing.setGithubUrl(dto.getGithubUrl());
        }

        if (dto.getTechStackIds() != null) {
            existing.setTechStack(skillLookupHelper.resolveSkills(dto.getTechStackIds()));
        }

        if (dto.getMembers() != null) {
            existing.setMembers(List.of());
            projectRepository.flush();
            existing.setMembers(resolveMembers(dto.getMembers(), existing));
        }

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    private Project findProjectOrThrow(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", developerId));
    }

    private List<ProjectMember> resolveMembers(
            List<ProjectMemberRequestDTO> memberRequests,
            Project project) {
        if (memberRequests == null || memberRequests.isEmpty()) {
            return new ArrayList<>();
        }

        List<ProjectMember> members = new ArrayList<>(memberRequests.size());
        Set<Long> seenDeveloperIds = new HashSet<>();

        for (ProjectMemberRequestDTO memberRequest : memberRequests) {
            Long developerId = memberRequest.getDeveloperId();
            if (developerId == null) {
                throw new BadRequestException("Member developerId must not be null.");
            }
            if (!seenDeveloperIds.add(developerId)) {
                throw new DuplicateResourceException(
                        "Duplicate member developerId " + developerId + " in project."
                );
            }
            Developer developer = findDeveloperOrThrow(developerId);
            ProjectMemberRole role = memberRequest.getRole() != null
                    ? memberRequest.getRole()
                    : ProjectMemberRole.CONTRIBUTOR;
            members.add(new ProjectMember(developer, project, role));
        }
        return members;
    }
}

package com.devconnect.DevConnect.dto.project;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.util.List;

/**
 * Request DTO for partial update of a Project (PATCH /api/v1/projects/{id}).
 * <p>
 * Null / omitted semantics: any field that is omitted or explicitly null in the JSON payload
 * leaves the existing value on the persisted Project unchanged. Only non-null fields are applied.
 * Passing an empty list {@code []} for {@code techStackIds} or {@code members} clears that collection,
 * whereas omitting or passing {@code null} preserves the existing collection.
 */
public class PatchProjectRequestDTO {

    @Size(min = 2, max = 150, message = "Project title must be between 2 and 150 characters")
    private String projectTitle;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    private Long ownerId;

    @URL(message = "Please enter a valid GitHub URL")
    private String githubUrl;

    private List<Long> techStackIds;

    private List<@Valid ProjectMemberRequestDTO> members;

    public PatchProjectRequestDTO() {}

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
    }

    public List<Long> getTechStackIds() {
        return techStackIds;
    }

    public void setTechStackIds(List<Long> techStackIds) {
        this.techStackIds = techStackIds;
    }

    public List<ProjectMemberRequestDTO> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberRequestDTO> members) {
        this.members = members;
    }
}

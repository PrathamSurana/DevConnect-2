package com.devconnect.DevConnect.dto.developer;

import com.devconnect.DevConnect.model.Developer;

/**
 * Bounded summary DTO representing a developer in nested project responses
 * without exposing full entity graphs or recursion.
 */
public class DeveloperSummaryDTO {

    private Long id;
    private String name;
    private String email;
    private String githubUrl;

    public DeveloperSummaryDTO() {}

    public static DeveloperSummaryDTO from(Developer developer) {
        if (developer == null) {
            return null;
        }
        DeveloperSummaryDTO dto = new DeveloperSummaryDTO();
        dto.id = developer.getDeveloperId();
        dto.name = developer.getName();
        dto.email = developer.getEmail();
        dto.githubUrl = developer.getGitHubURL();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
    }
}

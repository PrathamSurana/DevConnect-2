package com.devconnect.DevConnect.dto;

import com.devconnect.DevConnect.model.Skill;

/**
 * Bounded summary DTO for Skill records.
 */
public class SkillSummaryDTO {

    private Long id;
    private String name;
    private String category;

    public SkillSummaryDTO() {}

    public static SkillSummaryDTO from(Skill skill) {
        SkillSummaryDTO dto = new SkillSummaryDTO();
        dto.id = skill.getId();
        dto.name = skill.getName();
        dto.category = skill.getCategory();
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

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }
}

package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.SkillSummaryDTO;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/skills")
public class SkillController {

    private final SkillRepository skillRepository;

    public SkillController(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @GetMapping
    public ResponseEntity<List<SkillSummaryDTO>> getAllSkills() {
        List<SkillSummaryDTO> skills = skillRepository.findAll().stream()
                .map(SkillSummaryDTO::from)
                .toList();
        return ResponseEntity.ok(skills);
    }
}

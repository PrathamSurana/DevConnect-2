package com.devconnect.DevConnect.config;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds a baseline catalog of skills idempotently on startup so skill-based
 * associations and searches can be exercised immediately.
 */
@Component
public class SkillDataInitializer implements CommandLineRunner {

    private static final List<Skill> DEFAULT_SKILLS = List.of(
            new Skill("Java", "Backend"),
            new Skill("Spring Boot", "Backend"),
            new Skill("PostgreSQL", "Database"),
            new Skill("React", "Frontend"),
            new Skill("TypeScript", "Frontend"),
            new Skill("Python", "Backend"),
            new Skill("Docker", "DevOps"),
            new Skill("Kubernetes", "DevOps")
    );

    private final SkillRepository skillRepository;

    public SkillDataInitializer(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Override
    public void run(String... args) {
        for (Skill seed : DEFAULT_SKILLS) {
            if (!skillRepository.existsByNameIgnoreCase(seed.getName())) {
                skillRepository.save(new Skill(seed.getName(), seed.getCategory()));
            }
        }
    }
}

package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Shared lookup helper for resolving Skill IDs via {@link SkillRepository}.
 */
@Component
public class SkillLookupHelper {

    private final SkillRepository skillRepository;

    public SkillLookupHelper(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    /**
     * Resolves a list of skill IDs into persisted {@link Skill} entities, preserving unique order.
     * Throws {@link ResourceNotFoundException} if any referenced skill ID does not exist.
     */
    public List<Skill> resolveSkills(List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return new ArrayList<>();
        }

        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long id : skillIds) {
            if (id == null) {
                throw new BadRequestException("Skill ID entries must not be null.");
            }
            uniqueIds.add(id);
        }

        Map<Long, Skill> foundById = skillRepository.findAllById(uniqueIds).stream()
                .collect(Collectors.toMap(Skill::getId, Function.identity()));

        List<Skill> resolved = new ArrayList<>(uniqueIds.size());
        for (Long id : uniqueIds) {
            Skill skill = foundById.get(id);
            if (skill == null) {
                throw new ResourceNotFoundException("Skill", "id", id);
            }
            resolved.add(skill);
        }
        return resolved;
    }
}

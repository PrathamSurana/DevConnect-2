package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    boolean existsByProjectTitleIgnoreCaseAndOwner_DeveloperId(String projectTitle, Long ownerId);

    boolean existsByProjectTitleIgnoreCaseAndOwner_DeveloperIdAndProjectIdNot(
            String projectTitle, Long ownerId, Long projectId);

    List<Project> findByOwner_DeveloperId(Long developerId);

    /**
     * Finds distinct projects whose tech stack contains a skill with the given name (case-insensitive).
     */
    @Query("SELECT DISTINCT p FROM Project p JOIN p.techStack s WHERE LOWER(s.name) = LOWER(:skillName)")
    List<Project> findByTechStackSkillName(@Param("skillName") String skillName);

    /**
     * Finds distinct projects associated with a developer either as project owner or as an enrolled project member.
     */
    @Query("SELECT DISTINCT p FROM Project p LEFT JOIN p.members m " +
            "WHERE p.owner.developerId = :developerId OR m.developer.developerId = :developerId")
    List<Project> findProjectsByDeveloperId(@Param("developerId") Long developerId);
}

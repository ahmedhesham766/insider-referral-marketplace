package com.insider.referral.taxonomy;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    Optional<Skill> findByKey(String key);

    /** Skills whose name, or a word in it, starts with the text; most used first. */
    @Query(value = """
           select s.* from skills s left join opportunity_skills os on os.skill_id = s.id
           where s.key like concat(:q, '%') or s.key like concat('% ', :q, '%')
           group by s.id order by count(os.skill_id) desc, s.name limit 10
           """, nativeQuery = true)
    List<Skill> suggest(String q);
}

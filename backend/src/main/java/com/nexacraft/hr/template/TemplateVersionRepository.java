package com.nexacraft.hr.template;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TemplateVersionRepository extends JpaRepository<TemplateVersion, Long> {
    List<TemplateVersion> findByTemplateIdOrderByVersionNumberDesc(Long templateId);
}

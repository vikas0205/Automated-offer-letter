package com.nexacraft.hr.notification;

import com.nexacraft.hr.common.Exceptions;
import com.nexacraft.hr.company.CompanySettings;
import com.nexacraft.hr.company.CompanySettingsRepository;
import com.nexacraft.hr.security.UserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;
    private final CompanySettingsRepository companySettingsRepository;
    private final JavaMailSender mailSender;
    private final boolean mailEnabledProp;

    public NotificationService(
            NotificationRepository repository,
            CompanySettingsRepository companySettingsRepository,
            @Autowired(required = false) JavaMailSender mailSender,
            @Value("${app.mail.enabled:false}") boolean mailEnabledProp
    ) {
        this.repository = repository;
        this.companySettingsRepository = companySettingsRepository;
        this.mailSender = mailSender;
        this.mailEnabledProp = mailEnabledProp;
    }

    @Transactional
    public void notifyRole(String targetRole, String type, String title, String message, String entityType, Long entityId) {
        Notification n = new Notification();
        n.setTargetRole(targetRole);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setEntityType(entityType);
        n.setEntityId(entityId);
        repository.save(n);
    }

    @Transactional
    public void notifyUser(Long userId, String type, String title, String message, String entityType, Long entityId) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setEntityType(entityType);
        n.setEntityId(entityId);
        repository.save(n);
    }

    @Async
    public void sendEmailIfEnabled(String to, String subject, String body) {
        if (!mailEnabledProp || mailSender == null || to == null || to.isBlank()) {
            return;
        }
        try {
            CompanySettings settings = companySettingsRepository.findFirstByOrderByIdAsc().orElse(null);
            if (settings != null && !settings.isSmtpEnabled()) {
                return;
            }
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setTo(to);
            if (settings != null && settings.getSmtpSenderAddress() != null && !settings.getSmtpSenderAddress().isBlank()) {
                msg.setFrom(settings.getSmtpSenderAddress());
            }
            msg.setSubject(subject);
            msg.setText(body);
            mailSender.send(msg);
        } catch (Exception ex) {
            log.warn("Optional SMTP delivery failed for {}: {}", to, ex.getMessage());
        }
    }

    public List<Notification> listForUser(UserPrincipal principal) {
        Set<String> roles = principal.getRoleCodes().isEmpty() ? Set.of("VIEWER") : principal.getRoleCodes();
        return repository.findForUser(principal.getId(), roles);
    }

    public long unreadCount(UserPrincipal principal) {
        Set<String> roles = principal.getRoleCodes().isEmpty() ? Set.of("VIEWER") : principal.getRoleCodes();
        return repository.countUnreadForUser(principal.getId(), roles);
    }

    @Transactional
    public void markRead(Long id) {
        Notification n = repository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Notification not found"));
        n.setRead(true);
        n.setReadAt(Instant.now());
        repository.save(n);
    }

    @Transactional
    public void markAllRead(UserPrincipal principal) {
        for (Notification n : listForUser(principal)) {
            if (!n.isRead()) {
                n.setRead(true);
                n.setReadAt(Instant.now());
                repository.save(n);
            }
        }
    }
}

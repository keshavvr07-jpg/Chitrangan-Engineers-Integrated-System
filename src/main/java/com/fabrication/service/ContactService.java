package com.fabrication.service;

import com.fabrication.dto.Mapper;
import com.fabrication.dto.Requests.ContactRequest;
import com.fabrication.dto.Views.MessageView;
import com.fabrication.entity.ContactMessage;
import com.fabrication.exception.NotFoundException;
import com.fabrication.repository.ContactMessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ContactService {
    private final ContactMessageRepository repo;
    private final ActivityLogService log;

    public ContactService(ContactMessageRepository repo, ActivityLogService log) { this.repo = repo; this.log = log; }

    @Transactional
    public void submit(ContactRequest r) {
        ContactMessage m = new ContactMessage();
        m.setName(r.name().trim());
        m.setEmail(r.email().trim());
        m.setPhone(r.phone() == null || r.phone().isBlank() ? null : r.phone().trim());
        m.setMessage(r.message().trim());
        m = repo.save(m);
        log.log(m.getEmail(), "CONTACT_MESSAGE", "ContactMessage", m.getId(), "From " + m.getName());
    }

    @Transactional(readOnly = true)
    public List<MessageView> all() { return repo.findAllByOrderByCreatedAtDesc().stream().map(Mapper::message).toList(); }

    @Transactional
    public MessageView setSeen(Long id, boolean seen) {
        ContactMessage m = repo.findById(id).orElseThrow(() -> new NotFoundException("Message not found."));
        m.setSeen(seen);
        return Mapper.message(m);
    }

    @Transactional
    public void delete(Long id, String actor) {
        ContactMessage m = repo.findById(id).orElseThrow(() -> new NotFoundException("Message not found."));
        repo.delete(m);
        log.log(actor, "CONTACT_MESSAGE_DELETED", "ContactMessage", id, "From " + m.getName());
    }
}

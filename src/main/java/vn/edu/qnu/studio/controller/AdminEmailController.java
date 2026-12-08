package vn.edu.qnu.studio.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.edu.qnu.studio.entity.NotificationEmail;
import vn.edu.qnu.studio.repository.NotificationEmailRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/emails")
public class AdminEmailController {

    private final NotificationEmailRepository emailRepository;

    public AdminEmailController(NotificationEmailRepository emailRepository) {
        this.emailRepository = emailRepository;
    }

    @GetMapping
    public List<NotificationEmail> getAll() {
        return emailRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody NotificationEmail req) {
        if (req.getEmail() == null || req.getEmail().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email không được để trống"));
        }
        if (req.getType() == null || (req.getType() != 1 && req.getType() != 2)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Type phải là 1 hoặc 2"));
        }
        if (req.getActive() == null) {
            req.setActive(true);
        }
        return ResponseEntity.ok(emailRepository.save(req));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Map<String, Object> updates) {
        return emailRepository.findById(id).map(existing -> {
            if (updates.containsKey("type")) {
                existing.setType(Integer.valueOf(updates.get("type").toString()));
            }
            if (updates.containsKey("active")) {
                existing.setActive(Boolean.valueOf(updates.get("active").toString()));
            }
            if (updates.containsKey("email")) {
                existing.setEmail(updates.get("email").toString());
            }
            return ResponseEntity.ok(emailRepository.save(existing));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        if (!emailRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        emailRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("deleted", true));
    }
}


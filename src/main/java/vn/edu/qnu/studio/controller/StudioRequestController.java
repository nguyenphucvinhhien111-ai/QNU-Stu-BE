package vn.edu.qnu.studio.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.qnu.studio.entity.StudioRequest;
import vn.edu.qnu.studio.repository.StudioRequestRepository;
import vn.edu.qnu.studio.service.EmailService;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/requests")
public class StudioRequestController {

    private final StudioRequestRepository requestRepository;
    private final EmailService emailService;

    public StudioRequestController(StudioRequestRepository requestRepository, EmailService emailService) {
        this.requestRepository = requestRepository;
        this.emailService = emailService;
    }

    @PostMapping(value = "/submit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> submitRequest(
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam String phone,
            @RequestParam String department,
            @RequestParam String startDate,
            @RequestParam String session,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) MultipartFile[] attachments
    ) {
        StudioRequest req = new StudioRequest();
        req.setFullName(fullName);
        req.setEmail(email);
        req.setPhone(phone);
        req.setDepartment(department);
        req.setStartDate(startDate);
        req.setSession(session);
        req.setDescription(description);
        if (attachments != null && attachments.length > 0) {
            String names = Arrays.stream(attachments)
                    .filter(f -> f != null && !f.isEmpty())
                    .map(MultipartFile::getOriginalFilename)
                    .collect(Collectors.joining(", "));
            req.setAttachmentName(names);
        }
        req.setStatus("PENDING");
        req.setReviewToken(UUID.randomUUID().toString());

        StudioRequest saved = requestRepository.save(req);
        emailService.sendConfirmationToGuest(saved);
        emailService.sendToType1ForReview(saved, attachments);

        return ResponseEntity.ok(Map.of(
                "message", "Gửi đăng ký thành công",
                "id", saved.getId()
        ));
    }

    // 1-click duyệt trực tiếp từ link trong email
    @GetMapping(value = "/approve", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> approveFromEmail(@RequestParam String token) {
        StudioRequest req = requestRepository.findByReviewToken(token).orElse(null);
        if (req == null) {
            return ResponseEntity.badRequest().body("<h3>Token không hợp lệ hoặc không tồn tại.</h3>");
        }
        if (!"PENDING".equals(req.getStatus())) {
            return ResponseEntity.ok("<h3>Yêu cầu này đã được xử lý trước đó (" + req.getStatus() + ").</h3>");
        }

        req.setStatus("APPROVED");
        requestRepository.save(req);
        emailService.sendToType2OnApproved(req);

        return ResponseEntity.ok("""
                <div style="font-family: Arial, sans-serif; max-width: 500px; margin: 40px auto; padding: 24px; border: 1px solid #bbf7d0; background: #f0fdf4;">
                  <h2 style="color: #16a34a;">✓ Đã duyệt yêu cầu thành công!</h2>
                  <p>Thông tin đã được chuyển tiếp đến các email hạng 2.</p>
                </div>
                """);
    }

    @PostMapping("/reject")
    public ResponseEntity<?> rejectRequest(@RequestBody Map<String, String> body) {
        String token = body.get("token");
        String reason = body.get("reason");

        if (reason == null || reason.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Vui lòng nhập lý do từ chối"));
        }

        StudioRequest req = requestRepository.findByReviewToken(token).orElse(null);
        if (req == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Token không hợp lệ"));
        }
        if (!"PENDING".equals(req.getStatus())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Yêu cầu này đã được xử lý trước đó"));
        }

        req.setStatus("REJECTED");
        req.setRejectReason(reason);
        requestRepository.save(req);
        emailService.sendRejectionToGuest(req);

        return ResponseEntity.ok(Map.of("message", "Đã từ chối và gửi email phản hồi cho người yêu cầu."));
    }
}


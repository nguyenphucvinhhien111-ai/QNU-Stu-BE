package vn.edu.qnu.studio.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "email")
public class NotificationEmail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String email;

    // 1 = Email duyệt bước 1, 2 = Email nhận thông báo sau khi duyệt
    @Column(nullable = false)
    private Integer type;

    @Column(nullable = false)
    private Boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Integer getType() { return type; }
    public void setType(Integer type) { this.type = type; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}


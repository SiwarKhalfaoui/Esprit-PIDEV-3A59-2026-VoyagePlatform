package tn.esprit.entities;

public class Guide {

    private int    id;
    private String fullName;
    private String email;
    private String phone;
    private String imagePath;
    private String password;   // BCrypt hash — never shown in UI

    // ── Constructors ───────────────────────────────────────────────────────

    public Guide() {}

    /** Full constructor used by GuideService.mapRow() */
    public Guide(int id, String fullName, String email, String phone,
                 String imagePath, String password) {
        this.id        = id;
        this.fullName  = fullName;
        this.email     = email;
        this.phone     = phone;
        this.imagePath = imagePath;
        this.password  = password;
    }

    /** Backward-compatible constructor (no password) — used by admin CRUD */
    public Guide(int id, String fullName, String email, String phone, String imagePath) {
        this(id, fullName, email, phone, imagePath, null);
    }

    // ── Getters / Setters ──────────────────────────────────────────────────

    public int    getId()                            { return id; }
    public void   setId(int id)                      { this.id = id; }

    public String getFullName()                      { return fullName; }
    public void   setFullName(String fullName)       { this.fullName = fullName != null ? fullName.trim() : ""; }

    public String getEmail()                         { return email; }
    public void   setEmail(String email)             { this.email = email != null ? email.trim().toLowerCase() : ""; }

    public String getPhone()                         { return phone; }
    public void   setPhone(String phone)             { this.phone = phone != null ? phone.trim() : ""; }

    public String getImagePath()                     { return imagePath; }
    public void   setImagePath(String imagePath)     { this.imagePath = imagePath; }

    public String getPassword()                      { return password; }
    public void   setPassword(String password)       { this.password = password; }

    @Override
    public String toString() { return fullName; }
}

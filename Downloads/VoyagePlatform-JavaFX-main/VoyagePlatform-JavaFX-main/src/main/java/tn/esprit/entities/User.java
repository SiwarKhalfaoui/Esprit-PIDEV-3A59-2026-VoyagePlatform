package tn.esprit.entities;

public class User extends BaseEntity {

    private String email;
    private String roles;
    private String password;
    private String nom;
    private String prenom;
    private String tel;

    public User() {
        super();
        this.roles = "[]";
    }

    public User(int id, String email, String roles, String password,
                String nom, String prenom, String tel) {
        super();
        this.id = id;
        this.email = email;
        this.roles = roles;
        this.password = password;
        this.nom = nom;
        this.prenom = prenom;
        this.tel = tel;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRoles() {
        return roles;
    }

    public void setRoles(String roles) {
        this.roles = roles;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getTel() {
        return tel;
    }

    public void setTel(String tel) {
        this.tel = tel;
    }

    public String getRolesLabel() {
        if (roles == null || roles.isBlank()) {
            return "—";
        }
        return roles.replaceAll("[\\[\\]\"]", "")
                .replaceAll("\\s*,\\s*", ", ");

    }

    public String getRolesCsv() {
        if (roles == null || roles.isBlank()) {
            return "user";
        }
        return getRolesLabel()
                .replace("ROLE_ADMIN", "admin")
                .replace("ROLE_USER", "user");
    }

    public void setRolesFromCsv(String csv) {
        if (csv == null || csv.isBlank()) {
            this.roles = "[\"ROLE_USER\"]";
            return;
        }
        String[] parts = csv.split(",");
        StringBuilder json = new StringBuilder("[");
        boolean first = true;
        for (String part : parts) {
            String role = normalizeRole(part.trim());
            if (role.isEmpty()) continue;
            if (!first) json.append(",");
            json.append('\"').append(role).append('\"');
            first = false;
        }
        if (!first) {
            json.append(']');
            this.roles = json.toString();
        } else {
            this.roles = "[\"ROLE_USER\"]";
        }
    }

    public void setSingleRole(String role) {
        this.roles = "[\"" + normalizeRole(role) + "\"]";
    }

    public String getPrimaryRole() {
        if (roles == null || roles.isBlank()) {
            return "user";
        }
        String normalized = roles.toLowerCase();
        if (normalized.contains("admin")) {
            return "admin";
        }
        return "user";
    }

    public boolean isAdmin() {
        return "admin".equals(getPrimaryRole());
    }

    private String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            return "ROLE_USER";
        }
        String cleaned = role.trim().toUpperCase();
        if ("ADMIN".equals(cleaned) || "ROLE_ADMIN".equals(cleaned)) {
            return "ROLE_ADMIN";
        }
        return "ROLE_USER";
    }

    @Override
    public String toString() {
        return String.format("User{id=%d, email=%s, nom=%s, prenom=%s}",
                id, email, nom, prenom);
    }
}

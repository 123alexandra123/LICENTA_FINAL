package com.licenta.animalplatform.dto;

/**
 * conține tokenul de recuperare și parola nouă aleasă de utilizator
 */
public class ResetPasswordRequest {
    private String token;
    private String newPassword;

    /**
     * oferă acces la tokenul din această înregistrare
     */
    public String getToken() {
        return token;
    }

    /**
     * actualizează tokenul pentru această înregistrare
     */
    public void setToken(String token) {
        this.token = token;
    }

    /**
     * oferă acces la parola nouă din această înregistrare
     */
    public String getNewPassword() {
        return newPassword;
    }

    /**
     * actualizează parola nouă pentru această înregistrare
     */
    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}

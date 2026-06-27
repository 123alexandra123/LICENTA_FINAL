package com.licenta.animalplatform.dto;

/**
 * contine adresa de e-mail pentru care se solicita recuperarea parolei
 */
public class ForgotPasswordRequest {
    private String email;

    /**
     * ofera acces la adresa de e-mail pentru recuperarea parolei
     *
     * @return adresa de e-mail pentru care se cere resetarea parolei
     */
    public String getEmail() {
        return email;
    }

    /**
     * actualizeaza adresa de e-mail pentru recuperarea parolei
     *
     * @param email adresa de e-mail trimisa din formular
     */
    public void setEmail(String email) {
        this.email = email;
    }
}

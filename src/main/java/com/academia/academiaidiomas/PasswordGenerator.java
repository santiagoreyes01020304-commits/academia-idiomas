package com.academia.academiaidiomas;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Utilidad para generar el hash BCrypt de una contraseña.
 * Uso: pasar la contraseña como argumento del programa.
 */
public class PasswordGenerator {

    public static void main(String[] args) {

        if (args.length == 0) {
            System.out.println("Uso: PasswordGenerator <contraseña>");
            return;
        }

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        System.out.println("Hash BCrypt: " + encoder.encode(args[0]));
    }
}

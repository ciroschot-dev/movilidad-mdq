package com.example.movilidadmdq;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class MovilidadMdqApplication
{

    public static void main(String[] args)
    {
        // Render corre en hora de Londres (UTC): sin esto una búsqueda de las 22 h quedaba anotada al día siguiente
        TimeZone.setDefault(TimeZone.getTimeZone("America/Argentina/Buenos_Aires"));
        SpringApplication.run(MovilidadMdqApplication.class, args);
    }
}



package com.example.movilidadmdq.service;

import com.example.movilidadmdq.dto.ActualizarUsuarioRequest;
import com.example.movilidadmdq.dto.LoginRequest;
import com.example.movilidadmdq.dto.AuthResponse;
import com.example.movilidadmdq.dto.RegistroRequest;
import com.example.movilidadmdq.dto.UsuarioResponse;
import com.example.movilidadmdq.enums.Role;
import com.example.movilidadmdq.exception.EnlaceInvalidoException;
import com.example.movilidadmdq.exception.OperacionNoPermitidaException;
import com.example.movilidadmdq.exception.RecursoDuplicadoException;
import com.example.movilidadmdq.exception.RecursoNoEncontradoException;
import com.example.movilidadmdq.model.Usuario;
import com.example.movilidadmdq.repository.UsuarioRepository;
import com.example.movilidadmdq.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Maneja todo lo que tiene que ver con la cuenta del usuario.
 * <p>
 * Registro y login (devolviendo el token para autenticarse), edición del
 * propio perfil y eliminación de cuentas. Cada operación que toca datos de un
 * usuario valida primero que quien la pide sea el dueño (o un admin), así nadie
 * modifica ni borra la cuenta de otro.
 */
@Service
@RequiredArgsConstructor
public class UsuarioService
{
    private final UsuarioRepository usuarioRepository;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final MailService mailService;

    // Adónde apunta el enlace del mail: la pantalla del front que pide la contraseña nueva.
    @Value("${app.frontend-url:http://localhost:4200}")
    private String frontendUrl;

    public AuthResponse login(LoginRequest request)
    {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password())
        );

        // Si authenticate() no tiro excepcion, Spring Security ya valido que
        // el usuario existe y la password es correcta. Confiamos en eso y solo
        // recuperamos la entidad para armar el AuthResponse.
        Usuario usuario = usuarioRepository.findByUsername(request.username()).orElseThrow();
        return toAuthResponse(usuario);
    }

    public AuthResponse registrar(RegistroRequest request)
    {
        // Username y email son unicos: si ya existen, es un conflicto (409),
        // no un error de validacion. El handler global se encarga del status.
        if (usuarioRepository.findByUsername(request.username()).isPresent())
        {
            throw new RecursoDuplicadoException("Ese nombre de usuario ya está registrado");
        }
        if (usuarioRepository.findByEmail(request.email()).isPresent())
        {
            throw new RecursoDuplicadoException("Ese email ya está registrado");
        }

        Usuario usuario = new Usuario();
        usuario.setUsername(request.username());
        usuario.setEmail(request.email());
        usuario.setPassword(passwordEncoder.encode(request.password()));
        usuario.setRole(Role.USER);

        return toAuthResponse(usuarioRepository.save(usuario));
    }

    /**
     * Manda por mail un enlace para elegir una contraseña nueva (RF30).
     * <p>
     * Nunca falla ni avisa si el correo no tiene cuenta: el controller contesta
     * siempre lo mismo, así nadie puede averiguar qué mails están registrados.
     */
    public void pedirRecuperacion(String email)
    {
        usuarioRepository.findByEmail(email).ifPresent(usuario ->
        {
            // Freno: si ya mandamos un enlace hace menos de un minuto, no mandamos otro.
            // Sin esto, cualquiera puede llenarle la casilla a otro y gastar el cupo diario de Gmail.
            LocalDateTime ahora = LocalDateTime.now();
            if (usuario.getResetVence() != null && usuario.getResetVence().isAfter(ahora.plusMinutes(29)))
            {
                return;
            }

            String token = UUID.randomUUID().toString();
            usuario.setResetToken(token);
            usuario.setResetVence(ahora.plusMinutes(30));
            usuarioRepository.save(usuario);

            mailService.enviar(usuario.getEmail(), "Elegí una contraseña nueva en MovilidadMDQ",
                    "Hola " + usuario.getUsername() + ":\n\n"
                    + "Para elegir una contraseña nueva, entrá a este enlace (vence en 30 minutos):\n"
                    + frontendUrl + "/restablecer?token=" + token + "\n\n"
                    + "Si no lo pediste, ignorá este mail: tu contraseña sigue igual.");
        });
    }

    /**
     * Cambia la contraseña con el código del enlace. El código sirve una sola
     * vez: se borra al usarlo.
     */
    // shortcut: el código se guarda tal cual (sin hashear); alcanza porque vence a los 30 min y sirve una vez. Hashearlo si la app guarda datos sensibles.
    public void restablecer(String token, String password)
    {
        Usuario usuario = usuarioRepository.findByResetToken(token)
                .filter(u -> u.getResetVence() != null && u.getResetVence().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new EnlaceInvalidoException("El enlace no es válido o ya venció. Pedí uno nuevo."));

        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setResetToken(null);
        usuario.setResetVence(null);
        usuarioRepository.save(usuario);
    }

    public UsuarioResponse toResponse(Usuario usuario)
    {
        return new UsuarioResponse(usuario.getId(), usuario.getUsername(), usuario.getEmail(), usuario.getRole());
    }

    /**
     * Actualiza el perfil del usuario autenticado. El {@code id} del path debe
     * coincidir con la identidad logueada: nadie edita el perfil de otro.
     * La password solo se reemplaza (y reencripta) si viene una nueva.
     */
    public UsuarioResponse actualizarPerfil(Usuario usuario, Long id, ActualizarUsuarioRequest datos)
    {
        verificarIdentidad(usuario, id);

        // Username y email son únicos. Validamos antes de guardar (excluyendo al propio
        // usuario) para devolver un 409 claro en vez de un 500 de la capa de persistencia.
        if (usuarioRepository.findByUsername(datos.username())
                .filter(otro -> !otro.getId().equals(usuario.getId()))
                .isPresent())
        {
            throw new RecursoDuplicadoException("Ese nombre de usuario ya está registrado");
        }
        if (usuarioRepository.findByEmail(datos.email())
                .filter(otro -> !otro.getId().equals(usuario.getId()))
                .isPresent())
        {
            throw new RecursoDuplicadoException("Ese email ya está registrado");
        }

        usuario.setUsername(datos.username());
        usuario.setEmail(datos.email());
        if (datos.password() != null && !datos.password().isBlank())
        {
            usuario.setPassword(passwordEncoder.encode(datos.password()));
        }
        return toResponse(usuarioRepository.save(usuario));
    }

    /**
     * Busca un usuario por username o email (uso admin). Si no existe, 404.
     */
    public UsuarioResponse buscar(String query)
    {
        return usuarioRepository.findByUsername(query)
                .or(() -> usuarioRepository.findByEmail(query))
                .map(this::toResponse)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }

    /**
     * Elimina una cuenta. El usuario puede borrar la suya; un ADMIN puede borrar
     * cualquiera. En otro caso es una operación no permitida (403).
     */
    public void eliminarCuenta(Usuario solicitante, Long id)
    {
        boolean esPropia = solicitante.getId().equals(id);
        boolean esAdmin = solicitante.getRole() == Role.ADMIN;
        if (!esPropia && !esAdmin)
        {
            throw new OperacionNoPermitidaException("No tenés permiso para eliminar esta cuenta");
        }
        eliminarUsuario(id);
    }

    // Borra el usuario de la base. Privado: el control de permisos ya lo hizo
    // eliminarCuenta(), este helper solo se encarga del borrado en sí.
    private void eliminarUsuario(Long id)
    {
        usuarioRepository.findById(id)
                .ifPresentOrElse(
                        usuarioRepository::delete,
                        () ->
                        {
                            throw new RecursoNoEncontradoException("Usuario no encontrado");
                        }
                );
    }

    // Guard de pertenencia: el id del path tiene que ser el del usuario logueado.
    private void verificarIdentidad(Usuario usuario, Long id)
    {
        if (!usuario.getId().equals(id))
        {
            throw new OperacionNoPermitidaException("No tenés permiso para modificar los datos de otro usuario");
        }
    }

    private AuthResponse toAuthResponse(Usuario usuario)
    {
        String token = jwtService.generateToken(usuario);
        return new AuthResponse(usuario.getId(), usuario.getUsername(), usuario.getEmail(), token, usuario.getRole());
    }

}

package com.praticamodular.HospManager.service;

import static org.springframework.data.mongodb.core.query.Criteria.where;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.praticamodular.HospManager.exception.ConflitoException;
import com.praticamodular.HospManager.exception.RegraNegocioException;
import com.praticamodular.HospManager.model.ContaUsuario;
import com.praticamodular.HospManager.model.enums.PerfilUsuario;

@Service
public class ContaUsuarioService implements UserDetailsService {
    private static final Duration VALIDADE_CONVITE = Duration.ofHours(48);
    private final SecureRandom sorteio = new SecureRandom();
    private final MongoTemplate mongo;
    private final PasswordEncoder senhas;

    public ContaUsuarioService(MongoTemplate mongo, PasswordEncoder senhas) {
        this.mongo = mongo;
        this.senhas = senhas;
    }

    @Override
    public UsuarioAutenticado loadUserByUsername(String email) {
        ContaUsuario conta = mongo.findById(normalizarEmail(email), ContaUsuario.class);
        if (conta == null || conta.senhaHash() == null) {
            throw new UsernameNotFoundException("Credenciais inválidas");
        }
        return new UsuarioAutenticado(conta);
    }

    public String emitirConvite(String email, PerfilUsuario perfil) {
        byte[] bytes = new byte[32];
        sorteio.nextBytes(bytes);
        String convite = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        salvarConvite(email, perfil, convite);
        return convite;
    }

    public void prepararPrimeiroAdmin(String email, String convite) {
        try {
            salvarConvite(email, PerfilUsuario.ADMINISTRACAO, convite);
        } catch (ConflitoException existente) {
            ContaUsuario conta = mongo.findById(normalizarEmail(email), ContaUsuario.class);
            if (conta == null || conta.perfil() != PerfilUsuario.ADMINISTRACAO) throw existente;
        }
    }

    private void salvarConvite(String email, PerfilUsuario perfil, String convite) {
        Query pendente = Query.query(where("_id").is(normalizarEmail(email)).and("senhaHash").is(null));
        Update convitePendente = new Update()
                .set("perfil", perfil)
                .set("conviteHash", hashConvite(convite))
                .set("conviteExpiraEm", Instant.now().plus(VALIDADE_CONVITE));
        try {
            mongo.upsert(pendente, convitePendente, ContaUsuario.class);
        } catch (DuplicateKeyException erro) {
            throw new ConflitoException("Já existe uma conta ativa com este e-mail.");
        }
    }

    public void cadastrar(String email, String nome, String senha, String convite, PerfilUsuario perfil) {
        Query contaConvidada = Query.query(where("_id").is(normalizarEmail(email))
                .and("perfil").is(perfil)
                .and("senhaHash").is(null)
                .and("conviteHash").is(hashConvite(convite.strip()))
                .and("conviteExpiraEm").gt(Instant.now()));
        String erroConvite = "Convite inválido, expirado ou já utilizado para este perfil e e-mail.";
        if (!mongo.exists(contaConvidada, ContaUsuario.class)) throw new RegraNegocioException(erroConvite);
        Update ativacao = new Update().set("nome", nome.strip()).set("senhaHash", senhas.encode(senha))
                .unset("conviteHash").unset("conviteExpiraEm");
        if (mongo.updateFirst(contaConvidada, ativacao, ContaUsuario.class).getModifiedCount() != 1) {
            throw new RegraNegocioException(erroConvite);
        }
    }

    private static String normalizarEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private static String hashConvite(String convite) {
        try {
            return Base64.getEncoder().encodeToString(
                    MessageDigest.getInstance("SHA-256").digest(convite.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException erro) {
            throw new IllegalStateException("SHA-256 indisponível", erro);
        }
    }
}

package com.niltonpereira.usuario.business;

import com.niltonpereira.usuario.business.converter.UsuarioConverter;
import com.niltonpereira.usuario.business.dto.EnderecoDTO;
import com.niltonpereira.usuario.business.dto.TelefoneDTO;
import com.niltonpereira.usuario.business.dto.UsuarioDTO;
import com.niltonpereira.usuario.infrastructure.entity.Endereco;
import com.niltonpereira.usuario.infrastructure.entity.Telefone;
import com.niltonpereira.usuario.infrastructure.entity.Usuario;
import com.niltonpereira.usuario.infrastructure.exceptions.ConflictException;
import com.niltonpereira.usuario.infrastructure.exceptions.ResourceNotFoundException;
import com.niltonpereira.usuario.infrastructure.exceptions.UnauthorizedException;
import com.niltonpereira.usuario.infrastructure.repository.EnderecoRepository;
import com.niltonpereira.usuario.infrastructure.repository.TelefoneRepository;
import com.niltonpereira.usuario.infrastructure.repository.UsuarioRepository;
import com.niltonpereira.usuario.infrastructure.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioConverter usuarioConverter;
    private final PasswordEncoder  passwordEncoder ;
    private final JwtUtil jwtUtil;
    private final EnderecoRepository enderecoRepository;
    private final TelefoneRepository telefoneRepository;
    private final AuthenticationManager authenticationManager;

    public UsuarioDTO salvarUsuario(UsuarioDTO usuarioDTO){

        emailExiste(usuarioDTO.getEmail());
        usuarioDTO.setSenha(passwordEncoder.encode(usuarioDTO.getSenha()));
        // usuarioDTO transformou ele em uma Entidade
        Usuario usuario = usuarioConverter.paraUsuario(usuarioDTO);
        // salvou no banco de dados
        Usuario usuariosalvo = usuarioRepository.save(usuario);
        // converteu ele paraUsuarioDTO
        return usuarioConverter.paraUsuarioDTO(usuariosalvo);
    }

    public String autenticarUsuario(UsuarioDTO usuarioDTO){

    try {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(usuarioDTO.getEmail(), usuarioDTO.getSenha())
        );
        return jwtUtil.generateToken(authentication.getName());
     }catch (BadCredentialsException | UsernameNotFoundException | AuthorizationDeniedException e){
        throw new UnauthorizedException("Usuário ou senha inválidos " + e.getCause());
    }
    }


    public void emailExiste(String email){
        try {
            boolean existe = verificarEmailExistente(email);
            if (existe){
                throw new ConflictException("Email já cadastrado" + email);
            }
        }catch (ConflictException e){
            throw new ConflictException("Email já cadastrado" + e.getCause());
        }
    }


    public boolean verificarEmailExistente(String email){
        return usuarioRepository.existsByEmail(email);
    }

    public UsuarioDTO buscarUsuarioPorEmail(String email){
        try {
        return usuarioConverter.paraUsuarioDTO(usuarioRepository.findByEmail(email)
                .orElseThrow(
                        () -> new ResourceNotFoundException("Email não encontrado" + email)));

    } catch (ResourceNotFoundException e){
            throw new ResourceNotFoundException("Email não encontrado " + email);
        }
    }

    public void deleteUsuarioPorEmail(String email){
        usuarioRepository.deleteByEmail(email);
    }

    public UsuarioDTO atualizarDadosUsuario(String token, UsuarioDTO usuarioDTO){

        // Aqui buscamos o email do usuário através do token (tirar a obrigatoriedade do email)
        String email = jwtUtil.extractUsername(token.substring(7));

        //Criptografia de senha
        usuarioDTO.setSenha(usuarioDTO.getSenha() != null ? passwordEncoder.encode(usuarioDTO.getSenha()) : null);

        // BUsca os dados do usuário no banco de dados
        Usuario usuarioEntity = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Email não localizado"));

        //Mesclou os dados ue recebemos na requisição DTO com os dados do banco de dados
        Usuario usuario = usuarioConverter.updateUsuario(usuarioDTO, usuarioEntity);


        return usuarioConverter.paraUsuarioDTO(usuarioRepository.save(usuario));
    }
    public EnderecoDTO atualizarEndereco(Long idEndereco, EnderecoDTO enderecoDTO){
        Endereco entity = enderecoRepository.findById(idEndereco)
                .orElseThrow(() -> new ResourceNotFoundException("Id não encontrado " + idEndereco));

        Endereco endereco = usuarioConverter.updateEndereco(enderecoDTO, entity);

        return usuarioConverter.paraEnderecoDTO(enderecoRepository.save(endereco));
    }

    public TelefoneDTO atualizaTelefone(Long idTelefone, TelefoneDTO telefoneDTO){
        Telefone entity = telefoneRepository.findById(idTelefone)
                .orElseThrow(() -> new ResourceNotFoundException("Id não encontrado " + idTelefone));

        Telefone telefone = usuarioConverter.upadateTelefone(telefoneDTO, entity);

        return usuarioConverter.paraTelefoneDTO(telefoneRepository.save(telefone));
    }

    // Cadastra endereco pelo token jwt

    public EnderecoDTO cadastraEndereco(String token, EnderecoDTO enderecoDTO){

        //pega o token e extrair o email
        String email = jwtUtil.extractUsername(token.substring(7));

        //busca os dados do usuario, busca pelo id
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Email não localizado " + email));

        // converte o dto e o usuario
        Endereco endereco = usuarioConverter.paraEnderecoEntity(enderecoDTO, usuario.getId());

        //salva
        Endereco enderecoEntity = enderecoRepository.save(endereco);

        // e retorna para a controle
        return usuarioConverter.paraEnderecoDTO(enderecoEntity);


    }

    public TelefoneDTO cadastraTelefone(String token, TelefoneDTO telefoneDTO){
        String email = jwtUtil.extractUsername(token.substring(7));
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Email não localizado " + email));

        Telefone telefone = usuarioConverter.paraTelefoneEntity(telefoneDTO, usuario.getId());

        Telefone telefoneEntity = telefoneRepository.save(telefone);

        return usuarioConverter.paraTelefoneDTO(telefoneEntity);
    }
}

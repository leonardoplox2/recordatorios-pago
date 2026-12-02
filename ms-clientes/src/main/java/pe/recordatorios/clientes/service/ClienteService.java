package pe.recordatorios.clientes.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.recordatorios.clientes.dto.ClienteInput;
import pe.recordatorios.clientes.dto.CodigoVinculacion;
import pe.recordatorios.clientes.dto.VinculacionInput;
import pe.recordatorios.clientes.dto.ClientePatch;
import pe.recordatorios.clientes.dto.ClienteResponse;
import pe.recordatorios.clientes.model.Cliente;
import pe.recordatorios.clientes.model.EstadoDeuda;
import pe.recordatorios.clientes.repository.ClienteRepository;
import pe.recordatorios.clientes.repository.DeudaRepository;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor   // Lombok: crea el constructor → Spring inyecta los repositorios
@Transactional             // cada método es una transacción: si algo falla, se deshace todo
public class ClienteService {

    // Sin 0/O ni 1/I/L: evita confusiones si el código se dicta por teléfono
    private static final String ALFABETO = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int HORAS_VALIDEZ = 48;
    private static final SecureRandom RANDOM = new SecureRandom();   // aleatorio criptográfico: no se puede adivinar

    private final ClienteRepository clientes;
    private final DeudaRepository deudas;

    @Transactional(readOnly = true)
    public Page<ClienteResponse> listar(String q, String dni, Long telegramChatId, Pageable pageable) {
        String texto = (q == null || q.isBlank()) ? null : q.trim();
        return clientes.buscar(texto, dni, telegramChatId, pageable).map(ClienteResponse::de);
    }

    @Transactional(readOnly = true)
    public ClienteResponse obtener(Long id) {
        return ClienteResponse.de(buscar(id));
    }

    public ClienteResponse crear(ClienteInput in) {
        if (clientes.existsByDni(in.dni())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un cliente con DNI " + in.dni());
        }
        var c = new Cliente();
        c.setNombres(in.nombres());
        c.setApellidos(in.apellidos());
        c.setDni(in.dni());
        c.setEmail(limpio(in.email()));
        c.setTelefono(limpio(in.telefono()));
        c.setDireccion(limpio(in.direccion()));
        return ClienteResponse.de(clientes.save(c));
    }

    public ClienteResponse actualizar(Long id, ClientePatch in) {
        var c = buscar(id);
        if (in.dni() != null && !in.dni().equals(c.getDni()) && clientes.existsByDni(in.dni())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un cliente con DNI " + in.dni());
        }
        // PATCH: solo se copia lo que vino (null = "no cambiar")
        if (in.nombres() != null) c.setNombres(in.nombres());
        if (in.apellidos() != null) c.setApellidos(in.apellidos());
        if (in.dni() != null) c.setDni(in.dni());
        // en PATCH, enviar "" borra el campo (queda null)
        if (in.email() != null) c.setEmail(limpio(in.email()));
        if (in.telefono() != null) c.setTelefono(limpio(in.telefono()));
        if (in.direccion() != null) c.setDireccion(limpio(in.direccion()));
        if (in.telegramChatId() != null) c.setTelegramChatId(in.telegramChatId());
        return ClienteResponse.de(c);   // no hace falta save(): JPA guarda los cambios al cerrar la transacción
    }

    public void eliminar(Long id) {
        var c = buscar(id);
        if (deudas.existsByClienteIdAndEstadoNot(id, EstadoDeuda.PAGADA)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El cliente tiene deudas sin pagar");
        }
        deudas.deleteAll(c.getDeudas());   // solo quedan deudas pagadas
        clientes.delete(c);
    }

    public CodigoVinculacion generarCodigo(Long id) {
        var c = buscar(id);
        var codigo = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            codigo.append(ALFABETO.charAt(RANDOM.nextInt(ALFABETO.length())));
        }
        c.setCodigoVinculacion(codigo.toString());   // reemplaza cualquier código anterior
        c.setCodigoExpira(LocalDateTime.now().plusHours(HORAS_VALIDEZ));
        return new CodigoVinculacion(c.getCodigoVinculacion(), c.getCodigoExpira());
    }

    public ClienteResponse vincularTelegram(VinculacionInput in) {
        var c = clientes.findByCodigoVinculacion(in.codigo())
                .filter(x -> x.getCodigoExpira().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Código inválido o vencido"));
        c.setTelegramChatId(in.chatId());
        c.setCodigoVinculacion(null);   // un solo uso: ya no sirve
        c.setCodigoExpira(null);
        return ClienteResponse.de(c);
    }

    // "" o "   " se guardan como null: así "sin email" siempre es null y no a veces ""
    private static String limpio(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    Cliente buscar(Long id) {
        return clientes.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente " + id + " no existe"));
    }
}
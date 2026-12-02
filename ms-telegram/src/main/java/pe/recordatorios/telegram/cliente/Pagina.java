package pe.recordatorios.telegram.cliente;

import java.util.List;

public record Pagina<T>(List<T> content) {   // de la página de Spring solo nos interesa content
}
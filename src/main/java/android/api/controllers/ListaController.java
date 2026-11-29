package android.api.controllers;

import android.api.model.Lista;
import android.api.persistence.ListaRepository;
import java.security.Principal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/lista")
public class ListaController {
    private final ListaRepository listas;

    public ListaController(ListaRepository listas) {
        this.listas = listas;
    }

    @GetMapping
    public List<Lista> getList(Principal principal) {
        return listas.findAllByOwnerId(principal.getName());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Lista> getLista(@PathVariable String id, Principal principal) {
        return listas.findByIdAndOwnerId(id, principal.getName())
                .map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Lista> create(@RequestBody Lista lista, Principal principal) {
        if (lista.getId() != null) {
            return ResponseEntity.badRequest().build();
        }
        lista.setOwnerId(principal.getName());
        return ResponseEntity.ok(listas.save(lista));
    }

    @PutMapping
    public ResponseEntity<Lista> update(@RequestBody Lista lista, Principal principal) {
        if (lista.getId() == null) {
            return ResponseEntity.badRequest().build();
        }
        return listas.findByIdAndOwnerId(lista.getId(), principal.getName())
                .map(existing -> {
                    existing.setNome(lista.getNome());
                    existing.setprodutos(lista.getprodutos());
                    existing.setcomentario(lista.getcomentario());
                    return ResponseEntity.ok(listas.save(existing));
                }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Lista> delete(@PathVariable String id, Principal principal) {
        var existing = listas.findByIdAndOwnerId(id, principal.getName());
        if (existing.isEmpty() || listas.deleteByIdAndOwnerId(id, principal.getName()) == 0) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(existing.get());
    }
}

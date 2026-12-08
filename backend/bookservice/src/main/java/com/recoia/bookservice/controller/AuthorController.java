package com.recoia.bookservice.controller;
import com.recoia.bookservice.dto.AuthorDTO; import com.recoia.bookservice.service.AuthorService;
import jakarta.validation.Valid; import org.springframework.http.*; import org.springframework.web.bind.annotation.*; import java.util.List;
@RestController @RequestMapping("/api/authors")
public class AuthorController {
 private final AuthorService service; public AuthorController(AuthorService service){this.service=service;}
 @GetMapping public ResponseEntity<List<AuthorDTO>> all(){return ResponseEntity.ok(service.getAllAuthors());}
 @GetMapping("/{id}") public ResponseEntity<AuthorDTO> byId(@PathVariable Long id){return ResponseEntity.ok(service.getById(id));}
 @GetMapping("/search") public ResponseEntity<List<AuthorDTO>> search(@RequestParam(required=false) String name){return ResponseEntity.ok(service.searchAuthors(name));}
 @PostMapping public ResponseEntity<AuthorDTO> create(@RequestBody AuthorDTO dto){return ResponseEntity.status(HttpStatus.CREATED).body(service.create(dto));}
 @PutMapping("/{id}") public ResponseEntity<AuthorDTO> update(@PathVariable Long id,@RequestBody AuthorDTO dto){return ResponseEntity.ok(service.update(id,dto));}
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id){service.delete(id);return ResponseEntity.noContent().build();}
}

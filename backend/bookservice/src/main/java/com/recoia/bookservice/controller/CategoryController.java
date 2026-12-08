package com.recoia.bookservice.controller;
import com.recoia.bookservice.dto.CategoryDTO; import com.recoia.bookservice.service.CategoryService;
import org.springframework.http.*; import org.springframework.web.bind.annotation.*; import java.util.List;
@RestController @RequestMapping("/api/categories")
public class CategoryController {
 private final CategoryService service; public CategoryController(CategoryService service){this.service=service;}
 @GetMapping public ResponseEntity<List<CategoryDTO>> all(){return ResponseEntity.ok(service.getAllCategories());}
 @GetMapping("/{id}") public ResponseEntity<CategoryDTO> byId(@PathVariable Long id){return ResponseEntity.ok(service.getById(id));}
 @GetMapping("/search") public ResponseEntity<List<CategoryDTO>> search(@RequestParam(required=false) String name){return ResponseEntity.ok(service.searchCategories(name));}
 @PostMapping public ResponseEntity<CategoryDTO> create(@RequestBody CategoryDTO dto){return ResponseEntity.status(HttpStatus.CREATED).body(service.create(dto));}
 @PutMapping("/{id}") public ResponseEntity<CategoryDTO> update(@PathVariable Long id,@RequestBody CategoryDTO dto){return ResponseEntity.ok(service.update(id,dto));}
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id){service.delete(id);return ResponseEntity.noContent().build();}
}

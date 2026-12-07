package dev.learning.chapter;

import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile({"chapter-18", "chapter-20"})
class CatalogEndpoint {
  private final RemoteCatalog catalog;

  CatalogEndpoint(RemoteCatalog catalog) {
    this.catalog = catalog;
  }

  @GetMapping("/catalog/{topic}")
  Map<String, String> lookup(@PathVariable String topic) {
    return Map.of("content", catalog.lookup(topic));
  }
}

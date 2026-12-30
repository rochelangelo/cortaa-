package br.com.cortaae;

import org.springframework.data.jpa.repository.JpaRepository;

public interface Eventos extends JpaRepository<Evento, String> {

    @org.springframework.data.jpa.repository.Query(
    value = "select slug from evento where slug = :slug for update", nativeQuery = true)
    String travar(@org.springframework.data.repository.query.Param("slug") String slug);
    
}

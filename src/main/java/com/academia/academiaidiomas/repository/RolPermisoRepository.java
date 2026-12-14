package com.academia.academiaidiomas.repository;

import com.academia.academiaidiomas.model.RolPermiso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RolPermisoRepository extends JpaRepository<RolPermiso, Integer> {

}

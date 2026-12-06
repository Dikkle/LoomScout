package com.devotedtex.crm.prospects;
import org.springframework.data.jpa.repository.JpaRepository;
public interface OutreachSuppressionRepository extends JpaRepository<OutreachSuppression,Long>{boolean existsByEmailIgnoreCase(String email);}

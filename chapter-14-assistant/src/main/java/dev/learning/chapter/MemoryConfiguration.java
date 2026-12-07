package dev.learning.chapter;

import dev.learning.common.LegacyJdbcSessionImport;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import(LegacyJdbcSessionImport.class)
class MemoryConfiguration {}

package com.cp0.roa2companion

import com.cp0.roa2companion.infrastructure.config.properties.AppProperties
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableConfigurationProperties(AppProperties::class)
class RivalsOfAether2CompanionApplication

fun main(args: Array<String>) {
    runApplication<RivalsOfAether2CompanionApplication>(*args)
}

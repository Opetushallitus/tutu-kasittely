package fi.oph.tutu.backend.domain

import com.fasterxml.jackson.annotation.JsonIgnore
import com.fasterxml.jackson.core.{JsonParser, JsonToken}
import com.fasterxml.jackson.databind.{DeserializationContext, JsonDeserializer, JsonNode}

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

case class ImiPyynto(
  imiPyyntoNumero: Option[String] = None,
  imiPyyntoLahetetty: Option[LocalDateTime] = None,
  imiPyyntoVastattu: Option[LocalDateTime] = None
)

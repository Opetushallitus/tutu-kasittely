package fi.oph.tutu.backend.service

import fi.oph.tutu.backend.domain.*
import fi.oph.tutu.backend.repository.{YkViestiAiheRepository, YkViestiRepository}
import fi.oph.tutu.backend.utils.TutuJsonFormats
import org.slf4j.{Logger, LoggerFactory}
import org.springframework.stereotype.{Component, Service}

import java.time.LocalDateTime
import java.util.UUID

@Component
@Service
class YkViestiService(
  ykViestiRepository: YkViestiRepository,
  ykViestiAiheRepository: YkViestiAiheRepository
) extends TutuJsonFormats {
  val LOG: Logger = LoggerFactory.getLogger(classOf[YkViestiService])

  def isYkViesteja(
    userOid: String
  ): Boolean = {
    val saapuneet = ykViestiRepository.haeYkSaapuneetViestit(userOid)

    // Suodatetaan uudet käyttäjälle saapuneet viestit
    val uudetViestit = saapuneet.count(viesti => {
      !viesti.luettu.contains(userOid) && viesti.vastaanottajaOid.contains(userOid)
    })

    uudetViestit > 0
  }

  def haeHakemuksenYkViestiketjut(
    userOid: String,
    hakemusOid: String,
    sortDef: SortDef = SortDef.Asc
  ): Seq[YkViestiKetju] = {
    val ykViestit = ykViestiRepository.haeHakemuksenYkViestit(hakemusOid)

    val filteredYkViestit = ykViestit.filter(ykViesti => {
      ykViesti.lahettajaOid.contains(userOid) || ykViesti.lahetetty.nonEmpty
    })

    val aloitusViestitAsc = filteredYkViestit.filter(_.parentId.isEmpty).sortBy(_.luotu)
    val aloitusViestit    = if (sortDef == SortDef.Desc) aloitusViestitAsc.reverse else aloitusViestitAsc

    aloitusViestit.map { viesti =>
      val jatkoKasittelyt = filteredYkViestit.filter(_.parentId.contains(viesti.id)).sortBy(_.luotu)
      YkViestiKetju(
        aloitusViesti = viesti,
        jatkoKasittelyt = jatkoKasittelyt
      )
    }
  }

  def haeYkSaapuneetViestit(
    userOid: String,
    sortParam: Option[ListSortParam]
  ): Seq[YkViestiListItem] = {
    val saapuneetViestit = ykViestiRepository.haeYkSaapuneetViestit(userOid)
    val lahetetytViestit = ykViestiRepository.haeYkLahetetytViestit(userOid)

    val ykViestiList = saapuneetViestit
      .filter(viesti => viesti.parentId.isEmpty)
      .flatMap { viesti =>
        val vastaukset = lahetetytViestit
          .filter(_.parentId.contains(viesti.id))
          .filter(_.lahettajaOid.contains(userOid))
          .filter(_.tyyppi == YkViestiTyyppi.vastaus)
        val status: ViestinTila = if (vastaukset.nonEmpty) {
          ViestinTila.vastattu
        } else {
          ViestinTila.vastaamatta
        }
        val olenLukenut = viesti.luettu.contains(userOid)
        Some(
          YkViestiListItem(
            id = viesti.id,
            parentId = viesti.parentId,
            hakemusOid = viesti.hakemusOid.toString,
            asiatunnus = viesti.asiatunnus,
            esittelija = viesti.esittelija,
            lahettajaOid = viesti.lahettajaOid,
            vastaanottajaOid = viesti.vastaanottajaOid,
            luotu = viesti.luotu,
            luettu = olenLukenut,
            viesti = viesti.viesti,
            status = status,
            aihe = viesti.aihe,
            tyyppi = viesti.tyyppi
          )
        )
      }
    jarjestaViestilista(ykViestiList, sortParam)
  }

  def haeYkLahetetytViestit(
    userOid: String,
    sortParam: Option[ListSortParam]
  ): Seq[YkViestiListItem] = {
    val lahetetytViestit = ykViestiRepository.haeYkLahetetytViestit(userOid)
    val saapuneetViestit = ykViestiRepository.haeYkSaapuneetViestit(userOid)

    val ykViestiList = lahetetytViestit
      .filter(viesti => viesti.parentId.isEmpty)
      .flatMap { viesti =>
        val vastaukset = saapuneetViestit
          .filter(_.parentId.contains(viesti.id))
          .filter(_.vastaanottajaOid.contains(userOid))
          .filter(_.tyyppi == YkViestiTyyppi.vastaus)
          .filter(_.luettu.contains(userOid))
        val uudetVastaukset = saapuneetViestit
          .filter(_.parentId.contains(viesti.id))
          .filter(_.vastaanottajaOid.contains(userOid))
          .filter(_.tyyppi == YkViestiTyyppi.vastaus)
          .filterNot(_.luettu.contains(userOid))
        val status: ViestinTila = if (vastaukset.nonEmpty) {
          ViestinTila.vastattu
        } else if (uudetVastaukset.nonEmpty) {
          ViestinTila.uusiVastaus
        } else {
          ViestinTila.vastaamatta
        }
        val luettu = viesti.luettu.contains(viesti.vastaanottajaOid)

        Some(
          YkViestiListItem(
            id = viesti.id,
            parentId = viesti.parentId,
            hakemusOid = viesti.hakemusOid.toString,
            asiatunnus = viesti.asiatunnus,
            esittelija = viesti.esittelija,
            lahettajaOid = viesti.lahettajaOid,
            vastaanottajaOid = viesti.vastaanottajaOid,
            luotu = viesti.luotu,
            luettu = luettu,
            viesti = viesti.viesti,
            status = status,
            aihe = viesti.aihe,
            tyyppi = viesti.tyyppi
          )
        )
      }
    jarjestaViestilista(ykViestiList, sortParam)
  }

  private def jarjestaViestilista(
    ykViestiList: Seq[YkViestiListItem],
    sortParam: Option[ListSortParam]
  ): Seq[YkViestiListItem] = {
    sortParam match {
      case Some(ListSortParam(param, sortDef @ (SortDef.Asc | SortDef.Desc))) =>
        given Ordering[ViestinTila] = Ordering.by(_.ordinal)
        // Aihe järjestetään avaimen mukaan, ei käännetyn tekstin
        val jarjestetty = param match {
          case "lahetetty"  => ykViestiList.sortBy(_.luotu)
          case "aihe"       => ykViestiList.sortBy(_.aihe)
          case "esittelija" => ykViestiList.sortBy(_.esittelija)
          case "asiatunnus" => ykViestiList.sortBy(_.asiatunnus)
          case "tila"       => ykViestiList.sortBy(_.status)
          case _            => ykViestiList
        }
        if (sortDef == SortDef.Desc) jarjestetty.reverse else jarjestetty
      case _ => ykViestiList
    }
  }

  private def haeVastauksenVastaanottaja(
    hakemusOid: String,
    parentId: Option[String],
    vastaajaOid: String
  ): Option[String] = {
    parentId.flatMap { aloitusViestiId =>
      // Haetaan kaikki viestit, jotka kuuluvat samaan ketjuun
      val ketjunViestit = ykViestiRepository
        .haeHakemuksenYkViestit(hakemusOid)
        .filter(v => v.id.toString == aloitusViestiId || v.parentId.exists(_.toString == aloitusViestiId))

      // Haetaan ketjun viimeisin kysymys, joka on osoitettu vastaajalle
      val viimeisinKysymysVastaajalle = ketjunViestit
        .filter(v => v.tyyppi != YkViestiTyyppi.vastaus && v.lahetetty.nonEmpty)
        .filter(_.vastaanottajaOid.contains(vastaajaOid))
        .maxByOption(_.lahetetty)

      viimeisinKysymysVastaajalle
        .orElse(ketjunViestit.find(_.id.toString == aloitusViestiId))
        .flatMap(_.lahettajaOid)
    }
  }

  def tallennaHakemuksenYkViesti(
    hakemusOid: String,
    user: User,
    ykKysymys: YkKysymysDTO
  ): Unit = {
    val vastaanottajaOid =
      if (ykKysymys.tyyppi == YkViestiTyyppi.vastaus) {
        haeVastauksenVastaanottaja(hakemusOid, ykKysymys.parentId, user.userOid)
          .orElse(ykKysymys.vastaanottajaOid)
      } else {
        ykKysymys.vastaanottajaOid
      }

    ykKysymys.id match {
      case None => {
        ykViestiRepository.tallennaHakemuksenYkViesti(
          YkViesti(
            id = null,
            parentId = ykKysymys.parentId.map(UUID.fromString),
            hakemusOid = HakemusOid(hakemusOid),
            lahettajaOid = Some(user.userOid),
            vastaanottajaOid = vastaanottajaOid,
            viesti = ykKysymys.viesti,
            hakija = null,
            luoja = Some(user.userOid),
            lahetetty = Option.when(ykKysymys.laheta.contains(true))(LocalDateTime.now()),
            aihe = ykKysymys.aihe,
            tyyppi = ykKysymys.tyyppi
          )
        )
      }
      case Some(idStr) => {
        ykViestiRepository.haeYkViesti(hakemusOid, idStr) match {
          case Some(ykViesti) => {
            ykViestiRepository.muokkaaHakemuksenYkViestia(
              ykViesti.copy(
                vastaanottajaOid = vastaanottajaOid,
                viesti = ykKysymys.viesti,
                lahetetty = Option.when(ykKysymys.laheta.contains(true))(LocalDateTime.now()),
                aihe = ykKysymys.aihe,
                muokkaaja = Some(user.userOid)
              )
            )
          }
          case None => {
            throw NotFoundException(s"Yhteiskäsittelyn viesti ${ykKysymys.id.get} not found")
          }
        }
      }
    }
  }

  def vastaaHakemuksenYkViestiin(
    hakemusOid: String,
    user: User,
    ykVastaus: YkVastausDTO
  ): Unit = {
    if (ykVastaus.id.isEmpty) {
      throw NotFoundException(s"Yhteiskäsittelyn viesti id is null")
    }

    ykViestiRepository.haeYkViesti(hakemusOid, ykVastaus.id.get) match {
      case Some(ykViesti) =>
        ykViestiRepository.muokkaaHakemuksenYkViestia(
          ykViesti.copy(
            lahetetty = Option.when(ykVastaus.laheta.contains(true))(LocalDateTime.now()),
            muokkaaja = Some(user.userOid),
            tyyppi = ykVastaus.tyyppi
          )
        )
      case None => throw NotFoundException(s"Yhteiskäsittelyn viesti ${ykVastaus.id.get} not found")
    }
  }

  def merkitseYkViestiLuetuksi(
    hakemusOid: String,
    viestiId: String,
    user: User
  ): Unit = {
    ykViestiRepository.haeYkViesti(hakemusOid, viestiId) match {
      case Some(ykViesti) =>
        val viestiLuettavissa     = ykViesti.viesti.nonEmpty
        val viestistaEiLuettu     = !ykViesti.luettu.contains(user.userOid)
        val vastaanottajaLukijana = ykViesti.vastaanottajaOid.contains(user.userOid)

        if (viestistaEiLuettu && viestiLuettavissa && vastaanottajaLukijana) {
          ykViestiRepository.merkitseYkViestiLuetuksi(ykViesti.id, user.userOid)
        }

      case None => throw NotFoundException(s"Yhteiskäsittelyn viesti $viestiId not found")
    }
  }

  def poistaYkViesti(
    hakemusOid: HakemusOid,
    viestiId: String,
    userOid: UserOid
  ): Unit = {
    ykViestiRepository.haeYkViesti(hakemusOid.toString, viestiId) match {
      case Some(ykViesti) => {
        val viestiaEiLahetetty       = ykViesti.lahetetty.isEmpty
        val kysyjaPoistaaOmaaViestia = ykViesti.luoja.contains(userOid.toString)

        if (viestiaEiLahetetty && kysyjaPoistaaOmaaViestia) {
          ykViestiRepository.suoritaPoistaYkViesti(ykViesti.id)
        } else {
          throw Exception(s"Yhteiskäsittelyn viestiä $viestiId ei voida poistaa")
        }
      }
      case None => throw NotFoundException(s"Yhteiskäsittelyn viesti $viestiId not found")
    }
  }

  def haeYkViestiAiheet(): Seq[YkViestiAihe] = {
    ykViestiAiheRepository.haeYkViestinAiheet()
  }
}

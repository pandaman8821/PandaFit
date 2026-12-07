// ============================================================================
//  Panda Fit - GuiaRelojes.kt
//  0.3.3: "¿Que reloj tienes?" -> guia de conexion por marca y que datos
//  llegan. Honesto: solo el K56 Pro esta probado con un reloj real.
// ============================================================================
package com.pandafit.app.data

import android.content.Context
import com.pandafit.app.ai.Idioma
import com.pandafit.app.ble.BleProtocol

enum class TipoReloj(
    /** true = se busca por Bluetooth desde Panda Fit. */
    val buscaPorBluetooth: Boolean
) {
    K56_DAFIT(true), ESTANDAR(true), DEPORTE(true), WEAR_OS(false), OTRO(true), NINGUNO(false);

    fun nombre(): String = when (this) {
        K56_DAFIT -> Idioma.tr("K56 Pro, DaFit o Moyoung", "K56 Pro, DaFit or Moyoung", "K56 Pro, DaFit ou Moyoung", "K56 Pro, DaFit ou Moyoung", "K56 Pro, DaFit o Moyoung", "K56 Pro, DaFit oder Moyoung")
        ESTANDAR -> Idioma.tr("Amazfit, Xiaomi, Huawei u Honor", "Amazfit, Xiaomi, Huawei or Honor", "Amazfit, Xiaomi, Huawei ou Honor", "Amazfit, Xiaomi, Huawei ou Honor", "Amazfit, Xiaomi, Huawei o Honor", "Amazfit, Xiaomi, Huawei oder Honor")
        DEPORTE -> Idioma.tr("Garmin, Polar, Coros, Suunto o banda de pecho", "Garmin, Polar, Coros, Suunto or chest strap", "Garmin, Polar, Coros, Suunto ou cinta peitoral", "Garmin, Polar, Coros, Suunto ou ceinture cardio", "Garmin, Polar, Coros, Suunto o fascia cardio", "Garmin, Polar, Coros, Suunto oder Brustgurt")
        WEAR_OS -> Idioma.tr("Pixel Watch, Galaxy Watch, Fitbit u otro Wear OS", "Pixel Watch, Galaxy Watch, Fitbit or other Wear OS", "Pixel Watch, Galaxy Watch, Fitbit ou outro Wear OS", "Pixel Watch, Galaxy Watch, Fitbit ou autre Wear OS", "Pixel Watch, Galaxy Watch, Fitbit o altro Wear OS", "Pixel Watch, Galaxy Watch, Fitbit oder anderes Wear OS")
        OTRO -> Idioma.tr("Otro / no sé", "Other / not sure", "Outro / não sei", "Autre / je ne sais pas", "Altro / non so", "Anderes / weiß nicht")
        NINGUNO -> Idioma.tr("No tengo reloj", "I don't have a watch", "Não tenho relógio", "Je n'ai pas de montre", "Non ho un orologio", "Ich habe keine Uhr")
    }

    /** Que datos llegan y si esta probado. */
    fun queLee(): String = when (this) {
        K56_DAFIT -> Idioma.tr(
            "Lee pasos, sueño, pulso, oxígeno y batería. Probado con un K56 Pro real.",
            "Reads steps, sleep, heart rate, oxygen and battery. Tested with a real K56 Pro.",
            "Lê passos, sono, pulso, oxigênio e bateria. Testado com um K56 Pro real.",
            "Lit pas, sommeil, pouls, oxygène et batterie. Testé avec une vraie K56 Pro.",
            "Legge passi, sonno, battito, ossigeno e batteria. Provato con un K56 Pro reale.",
            "Liest Schritte, Schlaf, Puls, Sauerstoff und Akku. Mit einer echten K56 Pro getestet.")
        ESTANDAR, DEPORTE -> Idioma.tr(
            "Por Bluetooth solo llega el pulso en vivo (y oxígeno y batería si el reloj los comparte). Pasos y sueño, por Health Connect. Aún sin probar con estos relojes.",
            "Over Bluetooth only live heart rate arrives (plus oxygen and battery if shared). Steps and sleep via Health Connect. Not yet tested with these watches.",
            "Por Bluetooth só chega o pulso ao vivo (e oxigênio e bateria se o relógio compartilhar). Passos e sono, pelo Health Connect. Ainda não testado com esses relógios.",
            "En Bluetooth, seul le pouls en direct arrive (et oxygène et batterie s'ils sont partagés). Pas et sommeil via Health Connect. Pas encore testé avec ces montres.",
            "Via Bluetooth arriva solo il battito in diretta (e ossigeno e batteria se condivisi). Passi e sonno tramite Health Connect. Non ancora provato con questi orologi.",
            "Per Bluetooth kommt nur der Live-Puls (plus Sauerstoff und Akku, falls geteilt). Schritte und Schlaf über Health Connect. Mit diesen Uhren noch nicht getestet.")
        WEAR_OS -> Idioma.tr(
            "No se conecta por Bluetooth con otras apps: sus datos llegan por Health Connect.",
            "It doesn't connect over Bluetooth to other apps: its data arrives via Health Connect.",
            "Não conecta por Bluetooth com outros apps: os dados chegam pelo Health Connect.",
            "Elle ne se connecte pas en Bluetooth à d'autres apps : ses données arrivent via Health Connect.",
            "Non si collega via Bluetooth ad altre app: i dati arrivano tramite Health Connect.",
            "Sie verbindet sich nicht per Bluetooth mit anderen Apps: Daten kommen über Health Connect.")
        OTRO -> Idioma.tr(
            "Si es de la familia DaFit funcionará completo; si no, la app solo escucha el pulso.",
            "If it's from the DaFit family it will fully work; otherwise the app only listens to heart rate.",
            "Se for da família DaFit funcionará completo; se não, o app só escuta o pulso.",
            "S'il est de la famille DaFit, tout fonctionnera ; sinon l'app n'écoute que le pouls.",
            "Se è della famiglia DaFit funzionerà tutto; altrimenti l'app ascolta solo il battito.",
            "Gehört sie zur DaFit-Familie, funktioniert alles; sonst hört die App nur den Puls.")
        NINGUNO -> Idioma.tr(
            "El teléfono cuenta tus pasos. Lo demás lo anotas tú o llega por Health Connect.",
            "Your phone counts your steps. The rest you log yourself or it arrives via Health Connect.",
            "O telefone conta seus passos. O resto você anota ou chega pelo Health Connect.",
            "Le téléphone compte tes pas. Le reste, tu le notes ou il arrive via Health Connect.",
            "Il telefono conta i tuoi passi. Il resto lo annoti tu o arriva da Health Connect.",
            "Das Telefon zählt deine Schritte. Den Rest trägst du ein oder er kommt über Health Connect.")
    }

    fun pasos(): List<String> = when (this) {
        K56_DAFIT -> listOf(
            Idioma.tr("Carga el reloj y acércalo al teléfono.", "Charge the watch and keep it near the phone.", "Carregue o relógio e deixe perto do telefone.", "Charge la montre et garde-la près du téléphone.", "Carica l'orologio e tienilo vicino al telefono.", "Lade die Uhr und halte sie nah ans Telefon."),
            Idioma.tr("Cierra la app DaFit: muchos relojes solo hablan con una app a la vez.", "Close the DaFit app: many watches only talk to one app at a time.", "Feche o app DaFit: muitos relógios só falam com um app por vez.", "Ferme l'app DaFit : beaucoup de montres ne parlent qu'à une app à la fois.", "Chiudi l'app DaFit: molti orologi parlano con una sola app alla volta.", "Schließe die DaFit-App: viele Uhren sprechen nur mit einer App gleichzeitig."),
            Idioma.tr("Toca «Buscar pulsera» y elige tu reloj (sale arriba en la lista).", "Tap \"Find band\" and pick your watch (it shows at the top).", "Toque em «Buscar pulseira» e escolha seu relógio (aparece no topo).", "Touche « Chercher le bracelet » et choisis ta montre (elle apparaît en haut).", "Tocca «Cerca braccialetto» e scegli l'orologio (appare in alto).", "Tippe auf „Armband suchen“ und wähle deine Uhr (sie steht oben)."),
            Idioma.tr("La hora del reloj se ajusta en DaFit o en el propio reloj: Panda Fit nunca la cambia.", "Set the watch time in DaFit or on the watch: Panda Fit never changes it.", "A hora do relógio se ajusta no DaFit ou no próprio relógio: o Panda Fit nunca a muda.", "L'heure se règle dans DaFit ou sur la montre : Panda Fit ne la change jamais.", "L'ora si regola in DaFit o sull'orologio: Panda Fit non la cambia mai.", "Die Uhrzeit stellst du in DaFit oder an der Uhr ein: Panda Fit ändert sie nie.")
        )
        ESTANDAR -> listOf(
            Idioma.tr("En el reloj o en su app (Zepp, Mi Fitness, Huawei Salud) busca una opción tipo «Compartir frecuencia cardíaca». El nombre cambia según el modelo y no todos la tienen.", "On the watch or its app (Zepp, Mi Fitness, Huawei Health) look for an option like \"Share heart rate\". The name varies by model and not all have it.", "No relógio ou no app dele (Zepp, Mi Fitness, Huawei Saúde) procure uma opção tipo «Compartilhar frequência cardíaca». O nome muda e nem todos têm.", "Sur la montre ou son app (Zepp, Mi Fitness, Huawei Santé) cherche une option du type « Partager la fréquence cardiaque ». Le nom varie et toutes ne l'ont pas.", "Sull'orologio o nella sua app (Zepp, Mi Fitness, Huawei Salute) cerca un'opzione tipo «Condividi frequenza cardiaca». Il nome cambia e non tutti ce l'hanno.", "Suche an der Uhr oder in ihrer App (Zepp, Mi Fitness, Huawei Health) eine Option wie „Herzfrequenz teilen“. Der Name variiert, nicht alle haben sie."),
            Idioma.tr("Toca «Buscar pulsera» y elige tu reloj.", "Tap \"Find band\" and pick your watch.", "Toque em «Buscar pulseira» e escolha seu relógio.", "Touche « Chercher le bracelet » et choisis ta montre.", "Tocca «Cerca braccialetto» e scegli l'orologio.", "Tippe auf „Armband suchen“ und wähle deine Uhr."),
            Idioma.tr("Para pasos y sueño: activa Health Connect en la app de tu reloj y en Panda Fit (tarjeta Health Connect del Inicio).", "For steps and sleep: turn on Health Connect in your watch app and in Panda Fit (Health Connect card on Home).", "Para passos e sono: ative o Health Connect no app do relógio e no Panda Fit (cartão Health Connect do Início).", "Pour pas et sommeil : active Health Connect dans l'app de la montre et dans Panda Fit (carte Health Connect de l'accueil).", "Per passi e sonno: attiva Health Connect nell'app dell'orologio e in Panda Fit (scheda Health Connect della Home).", "Für Schritte und Schlaf: Health Connect in der Uhr-App und in Panda Fit aktivieren (Health-Connect-Karte auf der Startseite).")
        )
        DEPORTE -> listOf(
            Idioma.tr("Banda de pecho: póntela; se enciende al tocar la piel.", "Chest strap: put it on; it turns on when it touches your skin.", "Cinta peitoral: coloque; ela liga ao tocar a pele.", "Ceinture cardio : mets-la ; elle s'allume au contact de la peau.", "Fascia cardio: indossala; si accende a contatto con la pelle.", "Brustgurt: anlegen; er schaltet sich bei Hautkontakt ein."),
            Idioma.tr("Reloj: activa una opción tipo «Transmitir frecuencia cardíaca» (el nombre cambia según la marca).", "Watch: turn on an option like \"Broadcast heart rate\" (the name varies by brand).", "Relógio: ative uma opção tipo «Transmitir frequência cardíaca» (o nome muda por marca).", "Montre : active une option du type « Diffuser la fréquence cardiaque » (le nom varie).", "Orologio: attiva un'opzione tipo «Trasmetti frequenza cardiaca» (il nome cambia per marca).", "Uhr: aktiviere eine Option wie „Herzfrequenz übertragen“ (Name je nach Marke)."),
            Idioma.tr("Toca «Buscar pulsera» y elígelo en la lista.", "Tap \"Find band\" and pick it from the list.", "Toque em «Buscar pulseira» e escolha na lista.", "Touche « Chercher le bracelet » et choisis-le dans la liste.", "Tocca «Cerca braccialetto» e sceglilo dall'elenco.", "Tippe auf „Armband suchen“ und wähle es aus der Liste."),
            Idioma.tr("Pasos y sueño llegan por Health Connect si la app de tu reloj los comparte.", "Steps and sleep arrive via Health Connect if your watch app shares them.", "Passos e sono chegam pelo Health Connect se o app do relógio compartilhar.", "Pas et sommeil arrivent via Health Connect si l'app de ta montre les partage.", "Passi e sonno arrivano da Health Connect se l'app dell'orologio li condivide.", "Schritte und Schlaf kommen über Health Connect, wenn die Uhr-App sie teilt.")
        )
        WEAR_OS -> listOf(
            Idioma.tr("En la app oficial (Fitbit, Samsung Health, Pixel Watch…) activa que escriba en Health Connect.", "In the official app (Fitbit, Samsung Health, Pixel Watch…) let it write to Health Connect.", "No app oficial (Fitbit, Samsung Health, Pixel Watch…) ative a gravação no Health Connect.", "Dans l'app officielle (Fitbit, Samsung Health, Pixel Watch…) autorise l'écriture dans Health Connect.", "Nell'app ufficiale (Fitbit, Samsung Health, Pixel Watch…) attiva la scrittura su Health Connect.", "Erlaube in der offiziellen App (Fitbit, Samsung Health, Pixel Watch…) das Schreiben in Health Connect."),
            Idioma.tr("En Panda Fit, dale permiso en la tarjeta Health Connect del Inicio.", "In Panda Fit, grant access on the Health Connect card on Home.", "No Panda Fit, dê permissão no cartão Health Connect do Início.", "Dans Panda Fit, donne l'accès sur la carte Health Connect de l'accueil.", "In Panda Fit, concedi il permesso nella scheda Health Connect della Home.", "Erteile in Panda Fit den Zugriff auf der Health-Connect-Karte der Startseite."),
            Idioma.tr("No hace falta buscar el reloj por Bluetooth.", "No need to search for the watch over Bluetooth.", "Não precisa buscar o relógio por Bluetooth.", "Inutile de chercher la montre en Bluetooth.", "Non serve cercare l'orologio via Bluetooth.", "Du musst die Uhr nicht per Bluetooth suchen.")
        )
        OTRO -> listOf(
            Idioma.tr("Carga el reloj, ciérrale su app oficial y toca «Buscar pulsera».", "Charge the watch, close its official app and tap \"Find band\".", "Carregue o relógio, feche o app oficial e toque em «Buscar pulseira».", "Charge la montre, ferme son app officielle et touche « Chercher le bracelet ».", "Carica l'orologio, chiudi la sua app ufficiale e tocca «Cerca braccialetto».", "Lade die Uhr, schließe ihre offizielle App und tippe auf „Armband suchen“."),
            Idioma.tr("Si algo no llega, en «Tu reloj» abre «Ver informe» del diagnóstico y compártelo para mejorar la compatibilidad.", "If something is missing, open \"View report\" in \"Your watch\" and share it to improve compatibility.", "Se algo não chegar, em «Seu relógio» abra «Ver relatório» e compartilhe para melhorar a compatibilidade.", "S'il manque quelque chose, ouvre « Voir le rapport » dans « Ta montre » et partage-le pour améliorer la compatibilité.", "Se manca qualcosa, apri «Vedi rapporto» in «Il tuo orologio» e condividilo per migliorare la compatibilità.", "Fehlt etwas, öffne „Bericht ansehen“ unter „Deine Uhr“ und teile ihn, um die Kompatibilität zu verbessern.")
        )
        NINGUNO -> listOf(
            Idioma.tr("Deja que la app use el sensor de actividad del teléfono para contar pasos.", "Let the app use the phone's activity sensor to count steps.", "Deixe o app usar o sensor de atividade do telefone para contar passos.", "Laisse l'app utiliser le capteur d'activité du téléphone pour compter les pas.", "Lascia che l'app usi il sensore di attività del telefono per contare i passi.", "Erlaube der App, den Aktivitätssensor des Telefons zum Schrittzählen zu nutzen."),
            Idioma.tr("Si algún día compras reloj, lo conectas desde «Tu reloj».", "If you get a watch someday, connect it from \"Your watch\".", "Se um dia comprar relógio, conecte em «Seu relógio».", "Si un jour tu as une montre, connecte-la depuis « Ta montre ».", "Se un giorno prendi un orologio, collegalo da «Il tuo orologio».", "Wenn du mal eine Uhr hast, verbinde sie unter „Deine Uhr“.")
        )
    }
}

object GuiaRelojes {
    private const val PREFS = "panda_guia_reloj"
    private const val K_TIPO = "tipo"

    fun leer(ctx: Context): TipoReloj? = desdeClave(
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(K_TIPO, null)
    )

    fun guardar(ctx: Context, t: TipoReloj) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(K_TIPO, t.name).apply()
    }

    fun desdeClave(clave: String?): TipoReloj? = TipoReloj.entries.firstOrNull { it.name == clave }

    /** Sugiere el tipo a partir del nombre con el que se anuncia el reloj. */
    fun sugerir(nombre: String?): TipoReloj? {
        val n = nombre?.trim()?.uppercase().orEmpty()
        if (n.isEmpty()) return null
        if (BleProtocol.esRelojWearOs(nombre)) return TipoReloj.WEAR_OS
        if (listOf("K56", "DAFIT", "DA FIT", "MOYOUNG", "H BAND", "HBAND", "AGEFIT", "FITCLOUD").any { n.contains(it) }) return TipoReloj.K56_DAFIT
        if (listOf("AMAZFIT", "MI BAND", "MI SMART BAND", "XIAOMI", "REDMI", "HUAWEI", "HONOR").any { n.contains(it) }) return TipoReloj.ESTANDAR
        if (listOf("GARMIN", "POLAR", "COROS", "SUUNTO", "WAHOO", "HRM").any { n.contains(it) }) return TipoReloj.DEPORTE
        return null
    }
}

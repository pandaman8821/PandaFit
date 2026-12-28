// ============================================================================
//  Panda Fit - Novedades.kt
//  0.2.10: LO NUEVO DE CADA VERSION. Al abrir la app despues de actualizar se
//  muestra una ventana con las novedades de las versiones que aun no viste
//  (como mucho las 3 ultimas). En una instalacion nueva no sale nada.
//  Cada vez que se publique una version, se anade aqui su entrada.
// ============================================================================
package com.pandafit.app.data

import android.content.Context
import com.pandafit.app.ai.Idioma

data class Novedad(
    val versionCode: Int,
    val versionName: String,
    /** Puntos en el idioma del telefono; (texto, soloVersionCompleta). */
    val puntos: () -> List<Pair<String, Boolean>>
)

object Novedades {

    private const val PREFS = "panda_novedades"
    private const val K_VISTA = "ultima_version_vista"

    val LISTA: List<Novedad> = listOf(
        Novedad(71, "0.4.1") {
            listOf(
                Idioma.tr(
                    "Privacidad más clara: ahora la app dice exactamente qué datos recibe la IA cuando usas el asistente con tu clave. Incluye edad, peso, presión, oxígeno y comidas, que antes no se decían en todos los avisos.",
                    "Clearer privacy: the app now says exactly what data the AI receives when you use the assistant with your key. It includes age, weight, blood pressure, oxygen and meals, which not every notice mentioned before.",
                    "Privacidade mais clara: agora o app diz exatamente quais dados a IA recebe quando você usa o assistente com sua chave. Inclui idade, peso, pressão, oxigênio e refeições, que antes não apareciam em todos os avisos.",
                    "Confidentialité plus claire : l'app indique maintenant exactement quelles données l'IA reçoit quand tu utilises l'assistant avec ta clé. Cela inclut l'âge, le poids, la tension, l'oxygène et les repas, que tous les avis ne mentionnaient pas.",
                    "Privacy più chiara: ora l'app dice esattamente quali dati riceve l'IA quando usi l'assistente con la tua chiave. Include età, peso, pressione, ossigeno e pasti, che prima non comparivano in tutti gli avvisi.",
                    "Klarerer Datenschutz: Die App sagt jetzt genau, welche Daten die KI erhält, wenn du den Assistenten mit deinem Schlüssel nutzt. Dazu gehören Alter, Gewicht, Blutdruck, Sauerstoff und Mahlzeiten, die bisher nicht in allen Hinweisen standen."
                ) to false,
                Idioma.tr(
                    "En Perfil, abajo del todo, tienes la política de privacidad y el contacto.",
                    "At the bottom of Profile you'll find the privacy policy and contact.",
                    "No fim do Perfil você encontra a política de privacidade e o contato.",
                    "Tout en bas du Profil, tu trouveras la politique de confidentialité et le contact.",
                    "In fondo al Profilo trovi l'informativa sulla privacy e i contatti.",
                    "Ganz unten im Profil findest du die Datenschutzerklärung und den Kontakt."
                ) to false,
                Idioma.tr(
                    "Quitados los permisos de publicidad que traía una librería: la app no tiene anuncios.",
                    "Removed the advertising permissions a library brought in: the app has no ads.",
                    "Removidas as permissões de publicidade que uma biblioteca trazia: o app não tem anúncios.",
                    "Suppression des autorisations publicitaires apportées par une bibliothèque : l'app n'a pas de publicité.",
                    "Rimossi i permessi pubblicitari portati da una libreria: l'app non ha pubblicità.",
                    "Werbe-Berechtigungen einer Bibliothek entfernt: Die App hat keine Werbung."
                ) to true,
                Idioma.tr(
                    "Quitado el interruptor de la nube, que no estaba en uso: tus datos se quedan en el teléfono.",
                    "Removed the cloud switch, which wasn't in use: your data stays on your phone.",
                    "Removido o botão da nuvem, que não estava em uso: seus dados ficam no telefone.",
                    "Suppression de l'option cloud, qui n'était pas utilisée : tes données restent sur ton téléphone.",
                    "Rimosso l'interruttore del cloud, che non era in uso: i tuoi dati restano sul telefono.",
                    "Cloud-Schalter entfernt, der nicht in Gebrauch war: Deine Daten bleiben auf dem Handy."
                ) to false,
                Idioma.tr(
                    "Corregido: el botón del clima tapaba el texto si no habías dado la ubicación.",
                    "Fixed: the weather button covered the text if you hadn't allowed location.",
                    "Corrigido: o botão do clima cobria o texto se você não tivesse permitido a localização.",
                    "Corrigé : le bouton météo cachait le texte si la localisation n'était pas autorisée.",
                    "Corretto: il pulsante del meteo copriva il testo se non avevi consentito la posizione.",
                    "Behoben: Die Wetter-Schaltfläche verdeckte den Text, wenn der Standort nicht erlaubt war."
                ) to true
            )
        },
        Novedad(70, "0.3.10") {
            listOf(
                Idioma.tr(
                    "Versión final con firma propia: más segura y más ligera. Si vienes de una versión anterior, comprueba que tus datos están aquí antes de borrar la app vieja.",
                    "Final build with its own signature: safer and lighter. If you come from an earlier version, check that your data is here before deleting the old app.",
                    "Versão final com assinatura própria: mais segura e mais leve. Se você vem de uma versão anterior, confira se seus dados estão aqui antes de apagar o app antigo.",
                    "Version finale avec sa propre signature : plus sûre et plus légère. Si tu viens d'une version précédente, vérifie que tes données sont ici avant de supprimer l'ancienne app.",
                    "Versione finale con firma propria: più sicura e più leggera. Se vieni da una versione precedente, controlla che i tuoi dati siano qui prima di eliminare la vecchia app.",
                    "Endgültige Version mit eigener Signatur: sicherer und schlanker. Wenn du von einer früheren Version kommst, prüfe, ob deine Daten hier sind, bevor du die alte App löschst."
                ) to false
            )
        },
        Novedad(69, "0.3.9") {
            listOf(
                Idioma.tr(
                    "Chat más rápido: en modo Rápido el asistente empieza a contestar sin pararse a pensar antes. Si quieres un análisis más a fondo, elige Detallado en los ajustes del chat.",
                    "Faster chat: in Fast mode the assistant starts answering without stopping to think first. For a deeper analysis, choose Detailed in the chat settings.",
                    "Chat mais rápido: no modo Rápido o assistente começa a responder sem parar para pensar antes. Para uma análise mais profunda, escolha Detalhado nos ajustes do chat.",
                    "Chat plus rapide : en mode Rapide, l'assistant répond sans s'arrêter pour réfléchir. Pour une analyse plus poussée, choisis Détaillé dans les réglages du chat.",
                    "Chat più veloce: in modalità Veloce l'assistente inizia a rispondere senza fermarsi a pensare. Per un'analisi più approfondita, scegli Dettagliato nelle impostazioni della chat.",
                    "Schnellerer Chat: Im Modus Schnell antwortet der Assistent, ohne vorher lange nachzudenken. Für eine gründlichere Analyse wähle Ausführlich in den Chat-Einstellungen."
                ) to false
            )
        },
        Novedad(68, "0.3.8") {
            listOf(
                Idioma.tr(
                    "Copia de seguridad más completa: ahora guarda tus ayunos, lo que el asistente recuerda de ti y el orden del Inicio.",
                    "More complete backup: it now keeps your fasts, what the assistant remembers about you and your Home layout.",
                    "Backup mais completo: agora guarda seus jejuns, o que o assistente lembra de você e a ordem do Início.",
                    "Sauvegarde plus complète : elle garde désormais tes jeûnes, ce que l'assistant retient de toi et l'ordre de l'accueil.",
                    "Backup più completo: ora salva i digiuni, ciò che l'assistente ricorda di te e l'ordine della Home.",
                    "Vollständigere Sicherung: Sie enthält jetzt dein Fasten, was sich der Assistent über dich merkt, und die Reihenfolge der Startseite."
                ) to false,
                Idioma.tr(
                    "La voz natural ahora es siempre la de Gemini, aunque chatees con otra IA (OpenAI retira la suya en enero). Sin clave de Gemini, lee la voz del teléfono.",
                    "Natural voice is now always Gemini's, even if you chat with another AI (OpenAI retires its voice in January). Without a Gemini key, the phone voice reads.",
                    "A voz natural agora é sempre a do Gemini, mesmo que você converse com outra IA (a OpenAI retira a dela em janeiro). Sem chave do Gemini, lê a voz do telefone.",
                    "La voix naturelle est désormais toujours celle de Gemini, même avec une autre IA (OpenAI retire la sienne en janvier). Sans clé Gemini, la voix du téléphone lit.",
                    "La voce naturale ora è sempre quella di Gemini, anche se chatti con un'altra IA (OpenAI ritira la sua a gennaio). Senza chiave Gemini legge la voce del telefono.",
                    "Die natürliche Stimme kommt jetzt immer von Gemini, auch wenn du mit einer anderen KI chattest (OpenAI stellt seine im Januar ein). Ohne Gemini-Schlüssel liest die Handystimme."
                ) to false,
                Idioma.tr(
                    "Fotos de comida también con DeepSeek.",
                    "Meal photos now work with DeepSeek too.",
                    "Fotos de comida também com o DeepSeek.",
                    "Photos de repas aussi avec DeepSeek.",
                    "Foto dei pasti anche con DeepSeek.",
                    "Essensfotos jetzt auch mit DeepSeek."
                ) to true
            )
        },
        Novedad(67, "0.3.7") {
            listOf(
                Idioma.tr(
                    "Modelos de IA al día: Gemini Helium, GPT-6.3 Astra, Claude Sonnet 5.6 y Opus 5.6. Los retirados se cambian solos.",
                    "AI models up to date: Gemini Helium, GPT-6.3 Astra, Claude Sonnet 5.6 and Opus 5.6. Retired ones are replaced automatically.",
                    "Modelos de IA em dia: Gemini Helium, GPT-6.3 Astra, Claude Sonnet 5.6 e Opus 5.6. Os descontinuados são trocados sozinhos.",
                    "Modèles d'IA à jour : Gemini Helium, GPT-6.3 Astra, Claude Sonnet 5.6 et Opus 5.6. Les modèles retirés sont remplacés automatiquement.",
                    "Modelli IA aggiornati: Gemini Helium, GPT-6.3 Astra, Claude Sonnet 5.6 e Opus 5.6. Quelli ritirati si cambiano da soli.",
                    "KI-Modelle auf dem neuesten Stand: Gemini Helium, GPT-6.3 Astra, Claude Sonnet 5.6 und Opus 5.6. Eingestellte werden automatisch ersetzt."
                ) to true,
                Idioma.tr(
                    "Arreglado: los Claude actuales rechazaban las peticiones de la app.",
                    "Fixed: current Claude models were rejecting the app's requests.",
                    "Corrigido: os Claude atuais recusavam os pedidos do app.",
                    "Corrigé : les Claude actuels refusaient les requêtes de l'app.",
                    "Corretto: i Claude attuali rifiutavano le richieste dell'app.",
                    "Behoben: Aktuelle Claude-Modelle lehnten die Anfragen der App ab."
                ) to false
            )
        },
        Novedad(66, "0.3.6") {
            listOf(
                Idioma.tr(
                    "Comidas: escribe lo que comiste («2 panes, un vaso de jugo y una sopa») y pulsa «Calcular con IA»: te da las kcal y los macros aproximados.",
                    "Meals: type what you ate (\"2 slices of bread, a glass of juice and a soup\") and tap \"Calculate with AI\": you get approximate kcal and macros.",
                    "Refeições: escreva o que comeu («2 pães, um copo de suco e uma sopa») e toque em «Calcular com IA»: recebe as kcal e os macros aproximados.",
                    "Repas : écris ce que tu as mangé (« 2 pains, un verre de jus et une soupe ») et appuie sur « Calculer avec l'IA » : tu obtiens les kcal et macros approximatifs.",
                    "Pasti: scrivi cosa hai mangiato («2 panini, un bicchiere di succo e una zuppa») e tocca «Calcola con l'IA»: ottieni kcal e macro approssimativi.",
                    "Mahlzeiten: schreib, was du gegessen hast („2 Brötchen, ein Glas Saft und eine Suppe“) und tippe auf „Mit KI berechnen“: du bekommst ungefähre kcal und Makros."
                ) to true,
                Idioma.tr(
                    "Limpieza por dentro: fuera textos y código que ya no se usaban.",
                    "Internal cleanup: removed unused texts and code.",
                    "Limpeza interna: removidos textos e código sem uso.",
                    "Nettoyage interne : textes et code inutilisés supprimés.",
                    "Pulizia interna: rimossi testi e codice non usati.",
                    "Aufgeräumt: ungenutzte Texte und Code entfernt."
                ) to false
            )
        },
        Novedad(65, "0.3.5") {
            listOf(
                Idioma.tr(
                    "Comidas, peso y entrenamientos ahora viven en la base de datos: se guardan sin límite (antes, 400 comidas y 30 entrenos).",
                    "Meals, weight and workouts now live in the database: kept without limit (before, 400 meals and 30 workouts).",
                    "Refeições, peso e treinos agora ficam no banco de dados: sem limite (antes, 400 refeições e 30 treinos).",
                    "Repas, poids et entraînements vivent maintenant dans la base de données : sans limite (avant, 400 repas et 30 séances).",
                    "Pasti, peso e allenamenti ora sono nel database: senza limite (prima, 400 pasti e 30 allenamenti).",
                    "Mahlzeiten, Gewicht und Trainings liegen jetzt in der Datenbank: ohne Limit (vorher 400 Mahlzeiten und 30 Trainings)."
                ) to true,
                Idioma.tr(
                    "Se pasan solos al actualizar y las copias de seguridad siguen valiendo.",
                    "They move over automatically and your backups still work.",
                    "Passam sozinhos ao atualizar e os backups continuam valendo.",
                    "Ils passent tout seuls à la mise à jour et les sauvegardes restent valables.",
                    "Passano da soli con l'aggiornamento e i backup restano validi.",
                    "Sie werden beim Update automatisch übernommen und Sicherungen bleiben gültig."
                ) to false
            )
        },
        Novedad(64, "0.3.4") {
            listOf(
                Idioma.tr(
                    "Tu historial de días ahora vive en una base de datos: se guarda sin límite (antes, solo los últimos 400 días) y más rápido.",
                    "Your day history now lives in a database: kept without limit (before, only the last 400 days) and faster.",
                    "Seu histórico de dias agora fica num banco de dados: sem limite (antes, só os últimos 400 dias) e mais rápido.",
                    "Ton historique de jours vit maintenant dans une base de données : sans limite (avant, seulement 400 jours) et plus rapide.",
                    "Lo storico dei giorni ora è in un database: senza limite (prima, solo gli ultimi 400 giorni) e più veloce.",
                    "Dein Tagesverlauf liegt jetzt in einer Datenbank: ohne Limit (vorher nur die letzten 400 Tage) und schneller."
                ) to true,
                Idioma.tr(
                    "Tus datos se pasan solos al actualizar y las copias de seguridad siguen valiendo.",
                    "Your data moves over automatically and your backups still work.",
                    "Seus dados passam sozinhos ao atualizar e os backups continuam valendo.",
                    "Tes données sont transférées toutes seules et tes sauvegardes restent valables.",
                    "I tuoi dati passano da soli all'aggiornamento e i backup restano validi.",
                    "Deine Daten werden automatisch übernommen und Sicherungen bleiben gültig."
                ) to false
            )
        },
        Novedad(63, "0.3.3") {
            listOf(
                Idioma.tr(
                    "¿Qué reloj tienes? Guía de conexión por marca en la bienvenida y en «Tu reloj».",
                    "Which watch do you have? Brand-by-brand connection guide in the welcome and in \"Your watch\".",
                    "Qual relógio você tem? Guia de conexão por marca nas boas-vindas e em «Seu relógio».",
                    "Quelle montre as-tu ? Guide de connexion par marque à l'accueil et dans « Ta montre ».",
                    "Che orologio hai? Guida di collegamento per marca nel benvenuto e in «Il tuo orologio».",
                    "Welche Uhr hast du? Verbindungsanleitung je Marke in der Begrüßung und unter „Deine Uhr“."
                ) to true,
                Idioma.tr(
                    "Bloqueo con huella (opcional, en Perfil): protege tus datos de salud.",
                    "Fingerprint lock (optional, in Profile): protects your health data.",
                    "Bloqueio com digital (opcional, no Perfil): protege seus dados de saúde.",
                    "Verrouillage par empreinte (optionnel, dans Profil) : protège tes données de santé.",
                    "Blocco con impronta (opzionale, nel Profilo): protegge i tuoi dati di salute.",
                    "Fingerabdruck-Sperre (optional, im Profil): schützt deine Gesundheitsdaten."
                ) to true,
                Idioma.tr(
                    "Mejor con TalkBack: pestañas, resumen de hoy y Personalizar Inicio se leen bien.",
                    "Better with TalkBack: tabs, today's summary and Customize Home read properly.",
                    "Melhor com TalkBack: abas, resumo de hoje e Personalizar Início são lidos direito.",
                    "Mieux avec TalkBack : onglets, résumé du jour et Personnaliser l'accueil se lisent bien.",
                    "Meglio con TalkBack: schede, riepilogo di oggi e Personalizza Home si leggono bene.",
                    "Besser mit TalkBack: Tabs, Tagesübersicht und Startseite anpassen werden richtig vorgelesen."
                ) to false
            )
        },
        Novedad(62, "0.3.2") {
            listOf(
                Idioma.tr(
                    "Resumen de hoy arriba del Inicio. Toca una cifra para ir a su tarjeta.",
                    "Today's summary at the top of Home. Tap a number to jump to its card.",
                    "Resumo de hoje no topo do Início. Toque num número para ir ao cartão.",
                    "Résumé du jour en haut de l'accueil. Touche un chiffre pour aller à sa carte.",
                    "Riepilogo di oggi in cima alla Home. Tocca un numero per andare alla sua scheda.",
                    "Tagesübersicht oben auf der Startseite. Tippe auf eine Zahl, um zur Karte zu springen."
                ) to false,
                Idioma.tr(
                    "Personaliza el Inicio: ordena y oculta las tarjetas (abajo del todo).",
                    "Customize Home: reorder and hide cards (at the very bottom).",
                    "Personalize o Início: ordene e oculte os cartões (lá embaixo).",
                    "Personnalise l'accueil : réordonne et masque les cartes (tout en bas).",
                    "Personalizza la Home: riordina e nascondi le schede (in fondo).",
                    "Startseite anpassen: Karten sortieren und ausblenden (ganz unten)."
                ) to false,
                Idioma.tr(
                    "Confeti al cumplir tu meta de pasos, de agua o un ayuno.",
                    "Confetti when you hit your steps or water goal or finish a fast.",
                    "Confete ao bater a meta de passos, de água ou um jejum.",
                    "Des confettis quand tu atteins ton objectif de pas, d'eau ou un jeûne.",
                    "Coriandoli quando raggiungi l'obiettivo di passi, acqua o un digiuno.",
                    "Konfetti, wenn du dein Schritt- oder Wasserziel oder ein Fasten schaffst."
                ) to false,
                Idioma.tr(
                    "El diagnóstico BLE ahora está en \"Tu reloj\".",
                    "BLE diagnostics now live in \"Your watch\".",
                    "O diagnóstico BLE agora fica em \"Seu relógio\".",
                    "Le diagnostic BLE est maintenant dans « Ta montre ».",
                    "La diagnostica BLE ora è in \"Il tuo orologio\".",
                    "Die BLE-Diagnose ist jetzt unter „Deine Uhr“."
                ) to false
            )
        },
        Novedad(61, "0.3.1") {
            listOf(
                Idioma.tr(
                    "Ayuno intermitente (14:10, 16:8 o 18:6) con aviso al terminar, en Comidas.",
                    "Intermittent fasting (14:10, 16:8 or 18:6) with a notice when it ends, in Meals.",
                    "Jejum intermitente (14:10, 16:8 ou 18:6) com aviso ao terminar, em Refeições.",
                    "Jeûne intermittent (14:10, 16:8 ou 18:6) avec alerte à la fin, dans Repas.",
                    "Digiuno intermittente (14:10, 16:8 o 18:6) con avviso alla fine, in Pasti.",
                    "Intervallfasten (14:10, 16:8 oder 18:6) mit Hinweis am Ende, unter Mahlzeiten."
                ) to true,
                Idioma.tr(
                    "Menú del día con la IA: te propone lo que falta hoy y lo apuntas con un toque.",
                    "Today's menu with AI: it suggests what's left today and you log it in one tap.",
                    "Cardápio do dia com IA: sugere o que falta hoje e você anota com um toque.",
                    "Menu du jour avec l'IA : il propose ce qui reste et tu le notes en un geste.",
                    "Menù del giorno con l'IA: propone ciò che manca e lo annoti con un tocco.",
                    "Tagesmenü mit KI: schlägt vor, was heute fehlt, und du trägst es mit einem Tipp ein."
                ) to true
            )
        },
        Novedad(60, "0.2.10") {
            listOf(
                Idioma.tr(
                    "Meta de proteína según tu peso (1,2 / 1,6 / 2,0 g por kg) en Comidas.",
                    "Protein goal based on your weight (1.2 / 1.6 / 2.0 g per kg) in Meals.",
                    "Meta de proteína pelo seu peso (1,2 / 1,6 / 2,0 g por kg) em Refeições.",
                    "Objectif de protéines selon ton poids (1,2 / 1,6 / 2,0 g par kg) dans Repas.",
                    "Obiettivo di proteine in base al peso (1,2 / 1,6 / 2,0 g per kg) in Pasti.",
                    "Eiweißziel nach deinem Gewicht (1,2 / 1,6 / 2,0 g pro kg) unter Mahlzeiten."
                ) to true,
                Idioma.tr(
                    "El widget grande muestra las kcal comidas y el balance del día.",
                    "The large widget shows calories eaten and the day's balance.",
                    "O widget grande mostra as kcal comidas e o saldo do dia.",
                    "Le grand widget affiche les kcal mangées et le bilan du jour.",
                    "Il widget grande mostra le kcal mangiate e il bilancio del giorno.",
                    "Das große Widget zeigt gegessene kcal und die Tagesbilanz."
                ) to true,
                Idioma.tr(
                    "Exporta tu peso (y tus comidas) a CSV en Extras; el informe PDF ya incluye comidas y peso.",
                    "Export your weight (and meals) to CSV in Extras; the PDF report now includes meals and weight.",
                    "Exporte seu peso (e refeições) para CSV em Extras; o relatório PDF agora inclui refeições e peso.",
                    "Exporte ton poids (et tes repas) en CSV dans Extras ; le rapport PDF inclut repas et poids.",
                    "Esporta peso (e pasti) in CSV in Extra; il referto PDF ora include pasti e peso.",
                    "Exportiere Gewicht (und Mahlzeiten) als CSV unter Extras; der PDF-Bericht enthält jetzt beides."
                ) to false,
                Idioma.tr(
                    "Esta ventana: te cuenta lo nuevo después de cada actualización.",
                    "This window: it tells you what's new after each update.",
                    "Esta janela: mostra o que há de novo após cada atualização.",
                    "Cette fenêtre : elle te montre les nouveautés après chaque mise à jour.",
                    "Questa finestra: ti mostra le novità dopo ogni aggiornamento.",
                    "Dieses Fenster: Es zeigt dir nach jedem Update, was neu ist."
                ) to false
            )
        },
        Novedad(59, "0.2.9") {
            listOf(
                Idioma.tr(
                    "Escanea el código de barras de un producto y se rellenan las kcal y los macros (Open Food Facts).",
                    "Scan a product's barcode and the kcal and macros fill in (Open Food Facts).",
                    "Escaneie o código de barras e as kcal e macros se preenchem (Open Food Facts).",
                    "Scanne le code-barres d'un produit : kcal et macros se remplissent (Open Food Facts).",
                    "Scansiona il codice a barre: kcal e macro si compilano da soli (Open Food Facts).",
                    "Scanne den Barcode und kcal und Makros werden ausgefüllt (Open Food Facts)."
                ) to true,
                Idioma.tr(
                    "Health Connect recibe también tus comidas y tu peso (vuelve a activar el envío en Perfil).",
                    "Health Connect now also gets your meals and weight (turn sending on again in Profile).",
                    "O Health Connect também recebe refeições e peso (reative o envio no Perfil).",
                    "Health Connect reçoit aussi tes repas et ton poids (réactive l'envoi dans Profil).",
                    "Health Connect riceve anche pasti e peso (riattiva l'invio nel Profilo).",
                    "Health Connect bekommt jetzt auch Mahlzeiten und Gewicht (Senden im Profil neu aktivieren)."
                ) to false
            )
        },
        Novedad(58, "0.2.8") {
            listOf(
                Idioma.tr(
                    "Balance del día: lo que comiste menos lo que gastaste hasta ahora.",
                    "Daily balance: what you ate minus what you've burned so far.",
                    "Saldo do dia: o que você comeu menos o que gastou até agora.",
                    "Bilan du jour : ce que tu as mangé moins ce que tu as dépensé.",
                    "Bilancio del giorno: quello che hai mangiato meno quello che hai consumato.",
                    "Tagesbilanz: Gegessenes minus bisher Verbrauchtes."
                ) to true,
                Idioma.tr(
                    "Recordatorios de comida y la IA ve lo que comiste.",
                    "Meal reminders, and the AI sees what you ate.",
                    "Lembretes de refeição e a IA vê o que você comeu.",
                    "Rappels de repas, et l'IA voit ce que tu as mangé.",
                    "Promemoria dei pasti e l'IA vede cosa hai mangiato.",
                    "Essens-Erinnerungen, und die KI sieht, was du gegessen hast."
                ) to true,
                Idioma.tr(
                    "Registro de errores en Extras para copiarlo si algo falla.",
                    "Error log in Extras to copy if something fails.",
                    "Registro de erros em Extras para copiar se algo falhar.",
                    "Journal des erreurs dans Extras à copier en cas de souci.",
                    "Registro errori in Extra da copiare se qualcosa non va.",
                    "Fehlerprotokoll unter Extras zum Kopieren, wenn etwas schiefgeht."
                ) to false
            )
        }
    )

    /** Versiones con novedades sin ver (la mas nueva primero, como mucho [max]). Funcion pura. */
    fun pendientes(ultimaVista: Int, actual: Int, max: Int = 3): List<Novedad> =
        LISTA.filter { it.versionCode in (ultimaVista + 1)..actual }.sortedByDescending { it.versionCode }.take(max)

    fun ultimaVista(c: Context): Int = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(K_VISTA, -1)

    fun marcarVista(c: Context, versionCode: Int) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(K_VISTA, versionCode).apply()
    }

    /**
     * Que mostrar al abrir. En una instalacion nueva (nunca se guardo nada y la
     * app no se ha actualizado) no se muestra nada y se marca como vista.
     */
    fun alAbrir(c: Context, actual: Int): List<Novedad> {
        val vista = ultimaVista(c)
        if (vista < 0) {
            val esActualizacion = runCatching {
                val info = c.packageManager.getPackageInfo(c.packageName, 0)
                info.lastUpdateTime > info.firstInstallTime
            }.getOrDefault(false)
            if (!esActualizacion) {
                marcarVista(c, actual)
                return emptyList()
            }
            // Venia de una version sin esta ventana: se ensenan las ultimas novedades.
            return pendientes(0, actual)
        }
        return pendientes(vista, actual)
    }
}

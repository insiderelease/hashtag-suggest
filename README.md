# Hashtag Suggest

Applicazione Android per trovare profili Instagram potenzialmente interessati a un follow-back, analizzando hashtag recenti.

## 🎯 Obiettivo

L'app aiuta a identificare profili Instagram che potrebbero essere interessati a un follow-back, analizzando gli utenti che hanno recentemente pubblicato post con hashtag specifici.

## ✨ Caratteristiche

- **Nessun login classico**: Usa solo il cookie `sessionid` copiato manualmente dal browser
- **Anti-ban**: Header simili all'app ufficiale Instagram, delay random tra richieste (900-2200ms)
- **Nessuna azione automatica**: Apre i profili nell'app Instagram ufficiale tramite deeplink
- **Backup/Restore**: Esporta e importa la sessione in formato JSON
- **Filtri avanzati**: Filtra per followers, following, ratio, ultimo post
- **UI moderna**: Jetpack Compose con Material 3

## 🏗️ Architettura

```
:app          - Entry point, ViewModels, Navigation
:core         - Utility, DI modules, Logger
:data         - Repository, API, Models, Local storage
:domain       - Use cases, Repository interfaces
:ui           - Composables, Theme
```

## 🛠️ Tecnologie

- **Kotlin 100%**
- **Jetpack Compose** + Material 3
- **Hilt** per Dependency Injection
- **Coroutines + Flow** per programmazione asincrona
- **OkHttp + Retrofit** per networking
- **Coil** per caricamento immagini
- **EncryptedSharedPreferences** per sicurezza
- **DataStore** per preferenze
- **Navigation Compose** per navigazione

## 📋 Requisiti

- **minSdk**: 26 (Android 8.0)
- **targetSdk**: 35 (Android 15)
- **compileSdk**: 35

## 🚀 Setup

1. Clona il repository
2. Apri il progetto in Android Studio ( Hedgehog o superiore)
3. Sincronizza Gradle
4. Esegui su dispositivo/emulatore

## 📱 Come Usare

### Primo Avvio

1. All'avvio, l'app chiede di inserire il `sessionid` di Instagram
2. Per ottenerlo:
   - Apri Chrome sul PC
   - Vai su [instagram.com](https://instagram.com) e accedi
   - Premi F12 per aprire gli Strumenti di Sviluppo
   - Vai su **Application → Cookies → https://instagram.com**
   - Cerca `sessionid` e copia il valore
   - Cerca anche `ds_user_id` e `csrftoken`
3. Incolla i valori nell'app e premi "Verifica e Salva"

### Aggiungere Hashtag

1. Dalla schermata Home, premi "+ Aggiungi Hashtag"
2. Inserisci il nome dell'hashtag (senza #)
3. L'hashtag apparirà nella lista

### Avviare una Scansione

1. Tocca un hashtag nella lista
2. Premi "Avvia Scansione"
3. Attendi che l'app analizzi gli utenti
4. Visualizza i risultati filtrati

### Filtri

I filtri predefiniti sono:
- **Min Followers**: 600
- **Max Following**: 3000
- **Min Ratio**: 0.35 (35%)
- **Max giorni ultimo post**: 21
- **Escludi Business**: Sì
- **Escludi Verificati**: Sì

Puoi modificare i filtri dalla schermata Risultati.

### Backup Sessione

1. Vai in **Impostazioni**
2. Premi "Esporta" per creare un backup
3. Il file `hashtagsuggest_backup_YYYYMMDD.json` verrà salvato in Download
4. Per ripristinare su un altro dispositivo, premi "Importa"

## ⚠️ Note Importanti

### Sicurezza
- Il `sessionid` è equivalente alla password del tuo account
- **Non condividere mai il tuo sessionid!**
- I dati sono salvati in `EncryptedSharedPreferences`
- Il backup JSON contiene dati sensibili: conservalo in modo sicuro

### Limiti API
- Massimo **80 richieste per sessione di scan**
- Delay random **900-2200ms** tra richieste
- L'app avvisa quando ti avvicini al limite

### Sessione
- La sessione dura tipicamente **~20 giorni**
- L'app avvisa se la sessione sta per scadere
- Se vedi errori 429 o "challenge required", estrai nuovamente il sessionid

## 🔧 Configurazione Avanzata

### Header Instagram
Gli header sono configurati in `InstagramHeadersInterceptor.kt`:
```kotlin
User-Agent: Instagram 345.0.0.0.0 Android (30/11; 480dpi; ...)
X-IG-App-ID: 936619743392459
```

### Delay Interceptor
Il delay tra richieste è configurabile in `DelayInterceptor.kt`:
```kotlin
minDelayMs = 900
maxDelayMs = 2200
```

## 🐛 Debug

### Log Interno
- L'app mantiene un log interno in `/data/data/com.hashtagsuggest.app/cache/app_log.txt`
- Max size: 200 KB (rolling)
- Usa Timber per il logging in debug

### Errori Comuni

| Errore | Causa | Soluzione |
|--------|-------|-----------|
| 429 Too Many Requests | Rate limit | Attendi qualche minuto |
| Challenge Required | Instagram richiede verifica | Accedi dal browser e completa il challenge |
| Login Required | Sessione scaduta | Estrai nuovamente il sessionid |
| Network Error | Problema di connessione | Verifica la connessione internet |

## 📄 Licenza

MIT License - Vedi LICENSE per dettagli

## 🤝 Contributi

I contributi sono benvenuti! Per favore:
1. Fork il repository
2. Crea un branch (`git checkout -b feature/AmazingFeature`)
3. Commit le modifiche (`git commit -m 'Add some AmazingFeature'`)
4. Push al branch (`git push origin feature/AmazingFeature`)
5. Apri una Pull Request

## 📧 Contatti

Per domande o segnalazioni, apri una issue su GitHub.

---

**Disclaimer**: Questa app non è affiliata con Instagram. Usala a tuo rischio. Rispetta i Termini di Servizio di Instagram.

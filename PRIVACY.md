# NullSeek Desktop Privacy Policy

**Effective date:** December 1, 2026

NullSeek Desktop is an open-source app for Linux and Windows that lets you manage your own debrid accounts ([TorBox](https://torbox.app) and [Real-Debrid](https://real-debrid.com)). This policy explains what happens to your information when you use it.

## Summary

- NullSeek does **not** collect, store on any server, sell or share your personal data.
- There is no account with the NullSeek developer, and **no analytics, tracking or ads**.
- Everything you enter in the app stays on your computer.
- The app connects only to the services needed to work, listed below, and to the ones you add yourself.

## Data stored on your computer

NullSeek saves the following **only on your computer**, in its data folder:

- your debrid API keys or tokens and the account names you choose;
- the app settings, such as theme, language, download, DNS and other preferences;
- media players (Kodi, VLC), indexers and Stremio addons you configure, including the addresses, usernames and passwords you enter for them;
- your favourite titles and recent searches;
- the list of files in the Downloads tab, with the link each one came from.

The data folder is `$XDG_DATA_HOME/nullseek` (usually `~/.local/share/nullseek`) on Linux and `%APPDATA%\NullSeek` on Windows. Settings → Backup, data and about can open it. The developer has no access to this data. Deleting the folder deletes it.

Files you download with the built-in download manager, playlists and exported `.torrent` files are saved in the folders you choose, by default your Downloads folder.

**Backups:** if you use *Create backup*, the app writes a file to a location you choose. It contains your settings, accounts and API keys in plain text. The file is yours: it is never uploaded anywhere by the app, and you are responsible for keeping it safe.

**Debug logs:** when started with `-Dnullseek.debug=true`, the app prints its network requests to the terminal. Passwords and `Authorization` headers are hidden, but links can still contain your TorBox API key: check a log before sharing it.

## Network connections

To work, NullSeek connects directly from your computer to:

| Service | Why | What is sent |
|---|---|---|
| **TorBox** (torbox.app) | Manage your downloads, account and links, if you add a TorBox account | Your API key and the requests you make, such as adding or listing downloads |
| **Real-Debrid** (real-debrid.com) | The same, if you add a Real-Debrid account | Your token and the requests you make |
| **Debrid download servers** | Play or download the links you get | The link, which may include your API key (TorBox) |
| **IMDb** (imdb.com, media-imdb.com) | Title search and posters | The text you search for |
| **Cinemeta** (strem.io) | Movie and series details | IMDb IDs of the titles you open |

It also connects, only when you set them up or turn them on, to:

- a **DNS over HTTPS** resolver (Cloudflare, Google, Quad9 or one you enter), which receives the names of the servers the app contacts;
- **Stremio addons**, **indexers** and **media players** (Kodi, VLC) you add.

These services receive the requests needed to do what you ask, plus technical data any internet connection involves, such as your IP address. They are run by third parties with their own privacy policies, for example [TorBox](https://torbox.app), [Real-Debrid](https://real-debrid.com) and [IMDb](https://www.imdb.com/privacy). NullSeek has no control over them. NullSeek does not host or provide any of the content you search for, stream or download.

## Children

NullSeek is not directed at children and does not knowingly collect data from anyone, including children.

## Open source

NullSeek Desktop's source code is public at <https://github.com/LivingWithHippos/nullseek-desktop>, so anyone can check how the app handles data.

## Changes to this policy

If this policy changes, the updated version will be published in this file with a new effective date.

## Contact

For questions about this policy, open an issue at <https://github.com/LivingWithHippos/nullseek-desktop/issues>.

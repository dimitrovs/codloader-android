# Bundled icons

Every icon here comes from the Papirus icon theme, release 20250501
(https://github.com/PapirusDevelopmentTeam/papirus-icon-theme), by the
Papirus Development Team, licensed under the GNU General Public License
version 3 (see `LICENSE-Papirus`). No BlackBerry artwork is included.

- `svg/` holds the unmodified source SVGs (`panel-*` are from `Papirus-Dark/24x24`
  `panel` and `actions`; `dialog-*` from `Papirus/48x48/status`; the rest from
  `Papirus/64x64` `apps`, `places` and `devices`).
- The PNGs are renderings of those SVGs made with `packaging/icons/svg2png.py`
  (librsvg + cairo): application and folder icons at 72 px, dialog icons at
  56 px, banner indicators at 26 to 36 px.

Home screen entries and the icon each one uses are listed in
`src/main/java/dev/codloader/home/HomeModel.java`.

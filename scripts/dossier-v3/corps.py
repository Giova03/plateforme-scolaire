#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Scolaria v3.0 — Dossier de conception et d'integration (corps du PDF, ReportLab)."""
import hashlib
import os
import sys

SKILL = '/home/z/my-project/skills/pdf'
sys.path.insert(0, os.path.join(SKILL, 'scripts'))

from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_JUSTIFY, TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.units import inch
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.pdfmetrics import registerFontFamily
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import (CondPageBreak, Paragraph, PageBreak, SimpleDocTemplate,
                                Spacer, Table, TableStyle)
from reportlab.platypus.tableofcontents import TableOfContents

from pdf import install_font_fallback

# ---------- Polices ----------
FONT_DIR = '/usr/share/fonts'
pdfmetrics.registerFont(TTFont('FreeSerif', f'{FONT_DIR}/truetype/freefont/FreeSerif.ttf'))
pdfmetrics.registerFont(TTFont('FreeSerif-Bold', f'{FONT_DIR}/truetype/freefont/FreeSerifBold.ttf'))
pdfmetrics.registerFont(TTFont('FreeSerif-Italic', f'{FONT_DIR}/truetype/freefont/FreeSerifItalic.ttf'))
pdfmetrics.registerFont(TTFont('FreeSerif-BoldItalic', f'{FONT_DIR}/truetype/freefont/FreeSerifBoldItalic.ttf'))
pdfmetrics.registerFont(TTFont('DejaVuSans', f'{FONT_DIR}/truetype/dejavu/DejaVuSansMono.ttf'))
registerFontFamily('FreeSerif', normal='FreeSerif', bold='FreeSerif-Bold',
                   italic='FreeSerif-Italic', boldItalic='FreeSerif-BoldItalic')
registerFontFamily('DejaVuSans', normal='DejaVuSans', bold='DejaVuSans')
install_font_fallback()

# ---------- Palette (palette.cascade, copiee telle quelle) ----------
PAGE_BG = colors.HexColor('#f3f4f4')
SECTION_BG = colors.HexColor('#e8eaeb')
CARD_BG = colors.HexColor('#edeff0')
TABLE_STRIPE = colors.HexColor('#f1f2f2')
HEADER_FILL = colors.HexColor('#556973')
COVER_BLOCK = colors.HexColor('#567280')
BORDER = colors.HexColor('#a9bcc5')
ICON = colors.HexColor('#46748a')
ACCENT = colors.HexColor('#2186b9')
ACCENT_2 = colors.HexColor('#a8583e')
TEXT_PRIMARY = colors.HexColor('#1a1c1d')
TEXT_MUTED = colors.HexColor('#83898c')
SEM_SUCCESS = colors.HexColor('#4a7c5a')
SEM_WARNING = colors.HexColor('#997b41')

# ---------- Styles ----------
corps = ParagraphStyle('Corps', fontName='FreeSerif', fontSize=10.5, leading=16,
                       alignment=TA_JUSTIFY, textColor=TEXT_PRIMARY, spaceAfter=10)
intro = ParagraphStyle('Intro', parent=corps, fontName='FreeSerif-Italic',
                       textColor=TEXT_PRIMARY, spaceAfter=12)
h1 = ParagraphStyle('H1', fontName='FreeSerif-Bold', fontSize=19, leading=25,
                    textColor=HEADER_FILL, spaceBefore=18, spaceAfter=10)
h2 = ParagraphStyle('H2', fontName='FreeSerif-Bold', fontSize=14, leading=20,
                    textColor=TEXT_PRIMARY, spaceBefore=14, spaceAfter=8)
etiq = ParagraphStyle('Etiquette', fontName='FreeSerif', fontSize=9, leading=13,
                      textColor=TEXT_MUTED, spaceAfter=6)
titre_toc = ParagraphStyle('TitreToc', fontName='FreeSerif-Bold', fontSize=20,
                           leading=26, textColor=HEADER_FILL, spaceAfter=14)
cellule = ParagraphStyle('Cellule', fontName='FreeSerif', fontSize=9.5, leading=13,
                         alignment=TA_LEFT, textColor=TEXT_PRIMARY)
cellule_centre = ParagraphStyle('CelluleC', parent=cellule, alignment=TA_CENTER)
entete_tab = ParagraphStyle('EnteteTab', fontName='FreeSerif-Bold', fontSize=9.5,
                            leading=13, textColor=colors.white, alignment=TA_LEFT)
entete_tab_c = ParagraphStyle('EnteteTabC', parent=entete_tab, alignment=TA_CENTER)
citation = ParagraphStyle('Citation', fontName='FreeSerif-Italic', fontSize=10.5,
                          leading=16, leftIndent=24, textColor=TEXT_PRIMARY,
                          borderPadding=(4, 8, 4, 10), spaceBefore=8, spaceAfter=10)

LARGEUR = A4[0] - 2 * 0.9 * inch

# ---------- Gabarit avec TOC ----------
class TocDocTemplate(SimpleDocTemplate):
    def afterFlowable(self, flowable):
        if hasattr(flowable, 'bookmark_name'):
            niveau = getattr(flowable, 'bookmark_level', 0)
            texte = getattr(flowable, 'bookmark_text', '')
            cle = getattr(flowable, 'bookmark_key', '')
            self.notify('TOCEntry', (niveau, texte, self.page, cle))


def titre(texte, style, niveau=0):
    cle = 'h_' + hashlib.md5(texte.encode()).hexdigest()[:8]
    p = Paragraph(f'<a name="{cle}"/><b>{texte}</b>', style)
    p.bookmark_name = cle
    p.bookmark_level = niveau
    p.bookmark_text = texte
    p.bookmark_key = cle
    return p


SEUIL_ORPHELIN = (A4[1] - 2 * 0.9 * inch) * 0.15


def section(texte):
    return [CondPageBreak(SEUIL_ORPHELIN), titre(texte, h1, 0)]


def sous_section(texte):
    return [CondPageBreak(SEUIL_ORPHELIN * 0.7), titre(texte, h2, 1)]


def tableau(donnees, ratios, entete_centre=True):
    entete = entete_tab_c if entete_centre else entete_tab
    lignes = [[Paragraph(f'<b>{c}</b>', entete) for c in donnees[0]]]
    for ligne in donnees[1:]:
        lignes.append([Paragraph(c, cellule) for c in ligne])
    largeurs = [r * LARGEUR for r in ratios]
    t = Table(lignes, colWidths=largeurs, hAlign='CENTER', repeatRows=1)
    t.setStyle(TableStyle([
        ('BACKGROUND', (0, 0), (-1, 0), HEADER_FILL),
        ('ROWBACKGROUNDS', (0, 1), (-1, -1), [colors.white, TABLE_STRIPE]),
        ('GRID', (0, 0), (-1, -1), 0.5, BORDER),
        ('VALIGN', (0, 0), (-1, -1), 'MIDDLE'),
        ('LEFTPADDING', (0, 0), (-1, -1), 7),
        ('RIGHTPADDING', (0, 0), (-1, -1), 7),
        ('TOPPADDING', (0, 0), (-1, -1), 5),
        ('BOTTOMPADDING', (0, 0), (-1, -1), 5),
    ]))
    return t


def bloc(texte, style):
    """Paragraphe avec barre d'accent a gauche."""
    t = Table([[Paragraph(texte, style)]], colWidths=[LARGEUR * 0.97], hAlign='CENTER')
    t.setStyle(TableStyle([
        ('LINEBEFORE', (0, 0), (0, -1), 2.5, ACCENT),
        ('BACKGROUND', (0, 0), (-1, -1), CARD_BG),
        ('LEFTPADDING', (0, 0), (-1, -1), 12),
        ('RIGHTPADDING', (0, 0), (-1, -1), 10),
        ('TOPPADDING', (0, 0), (-1, -1), 8),
        ('BOTTOMPADDING', (0, 0), (-1, -1), 8),
    ]))
    return t


def pied_de_page(canvas, doc):
    canvas.saveState()
    canvas.setFont('FreeSerif', 8.5)
    canvas.setFillColor(TEXT_MUTED)
    canvas.drawString(0.9 * inch, 0.55 * inch, 'Scolaria v3.0 — Dossier de conception')
    canvas.drawRightString(A4[0] - 0.9 * inch, 0.55 * inch, str(canvas.getPageNumber()))
    canvas.setStrokeColor(BORDER)
    canvas.setLineWidth(0.5)
    canvas.line(0.9 * inch, 0.72 * inch, A4[0] - 0.9 * inch, 0.72 * inch)
    canvas.restoreState()


# ---------- Contenu ----------
story = []

# Sommaire
toc = TableOfContents()
toc.levelStyles = [
    ParagraphStyle('TOC1', fontName='FreeSerif-Bold', fontSize=11.5, leading=18,
                   leftIndent=6, textColor=TEXT_PRIMARY),
    ParagraphStyle('TOC2', fontName='FreeSerif', fontSize=10, leading=15,
                   leftIndent=24, textColor=TEXT_PRIMARY),
]
story.append(Paragraph('<b>Sommaire</b>', titre_toc))
story.append(toc)
story.append(PageBreak())

# ===== 1. Synthese et faisabilite =====
story.extend(section('1. Synthese et etude de faisabilite'))
story.append(Paragraph(
    "Scolaria est deja en production interne dans sa version 1.2.0 : comptes et roles, eleves et "
    "classes, notes sur 20 par pas de 0,25, bulletins ponderes, emploi du temps, messagerie "
    "controlee, securite JWT avec rotation des jetons, 124 tests backend et 29 tests frontend "
    "verts, publication GitHub et integration continue. La version 3.0 ajoute une ambition "
    "nouveaux : transformer ce socle en plateforme scolaire intelligente, mobile-first et pilotee "
    "par les donnees, capable de servir les etablissements d'Afrique francophone.", corps))
story.append(Paragraph(
    "La question posee n'etait pas de reconstruire mais d'etendre. Le diagnostic de faisabilite "
    "conduit module par module aboutit a une conclusion claire : environ 60 % du perimetre demande "
    "repose sur des extensions naturelles du modele existant (notes, bulletins, perimetres, "
    "messagerie deja en place), 30 % demande de nouvelles tables et de nouveaux services mais "
    "aucune rupture architecturale, et 10 % seulement exige des dependances externes (PWA "
    "complete, notifications SMS et WhatsApp, paiements Mobile Money) qu'il faut traiter comme des "
    "integrations de fournisseurs et non comme du code applicatif. Ce dossier documente les decisions de "
    "protection l'existant : migrations strictement additives, aucun endpoint modifie, "
    "toutes les suites de tests relancees apres chaque incrémentation.", corps))
story.extend(sous_section('1.1 Verdict de faisabilite par module'))
story.append(tableau([
    ['Module', 'Fais.', 'Eff.', 'Prio.', 'Verdict'],
    ['Tableau de bord executif (KPI, graphiques)', 'Totale', '2 sem.', 'P1',
     'Livre : service + endpoints + seed demo'],
    ['Systeme de deliberation (rangs, credits, decisions)', 'Totale', '2 sem.', 'P1',
     'Livre : moteur complet + tests, UI sprint 3'],
    ['Guardian AI (scores, alertes, recommandations)', 'Totale', '3 sem.', 'P1',
     'Livre : moteur statistique explicable, sans dependance externe'],
    ['Recherche globale CTRL+K', 'Totale', '1 sem.', 'P1',
     'Livre : backend role-scope + palette frontend'],
    ['Profil 360 degres et vie scolaire', 'Haute', '3 sem.', 'P2',
     'Tables V3 pretes (absences, retards, discipline), services sprint 4'],
    ['Scolaria Insights (previsions, comparaisons)', 'Haute', '2 sem.', 'P2',
     'Modele defini (section 9), implementation sprint 5'],
    ['Import / export intelligent (Excel, CSV, JSON)', 'Haute', '3 sem.', 'P2',
     'Bibliotheques matures ; mapping automatique en 2 temps'],
    ['Bulletins PDF de masse, QR code, ZIP par classe', 'Haute', '3 sem.', 'P2',
     'Le calcul existe deja ; production PDF sprint 7'],
    ['Finance (frais, Mobile Money, relances)', 'Haute', '4 sem.', 'P2',
     'Tables pretes ; passerelle paiement = integration fournisseur'],
    ['PWA complete (hors ligne, installation)', 'Moyenne', '2 sem.', 'P3',
     'Manifeste livre ; service worker et strategie cache sprint 8'],
    ['Notifications SMS / WhatsApp / push', 'Moyenne', '3 sem.', 'P3',
     'Couche abstraite canal, fournisseurs a contractualiser'],
    ['Transport scolaire geolocalise', 'Moyenne', '4 sem.', 'P3',
     'Nouveau domaine complet, a cadrer apres S6'],
    ['Gamification eleve style Duolingo', 'Haute', '3 sem.', 'P3',
     'Tables badges et objectifs pretes, moteur sprint 8'],
], [0.28, 0.12, 0.10, 0.10, 0.40]))
story.append(Spacer(1, 6))
story.append(Paragraph('Tableau 1 — Verdict de faisabilite et priorisation des modules v3.', etiq))
story.extend(sous_section('1.2 Reconciliation de la pile technique demandee'))
story.append(Paragraph(
    "Le brief v3 mentionne plusieurs librairies de l'ecosysteme React. Le projet repose depuis le "
    "debut sur Angular 19.2 avec TypeScript strict, et remplacer ce socle serait exactement ce que "
    "la consigne interdit : tout casser. La decision d'architecture est donc de conserver Angular "
    "et de couvrir chaque besoin exprime par son equivalent natif, sans dependance hybride.", corps))
story.append(tableau([
    ['Besoin exprime (ecosysteme React)', 'Equivalent retenu dans Scolaria', 'Justification'],
    ['React Query', 'Intercepteur RxJS + signals Angular deja en place',
     'Rafraichissement single-flight des jetons et cache de requetes deja operationnels'],
    ['Zustand', 'signals() Angular 19', 'Gestion d etat locale reactive sans librairie'],
    ['Framer Motion', 'Animations CSS + transitions Tailwind',
     'Micro-interactions fluides, zero bundle supplementaire'],
    ['Recharts', 'Composants graphiques SVG maison',
     'Plein controle du design system Indigo nuit, bundle minimal'],
    ['Shadcn UI', 'Design system existant (cartes, champs, etiquette, boutons)',
     'Deja construit et teste sur toute l application'],
    ['OpenAI GPT / Mistral / DeepSeek / Llama', 'Couche adaptateur PorteIA (sprint 5)',
     'Contrat unique, fournisseurs substituables, degradation gracieuse'],
], [0.28, 0.32, 0.40]))
story.append(Spacer(1, 6))
story.append(Paragraph('Tableau 2 — Correspondance de la pile demandee avec les choix retenus.', etiq))
story.append(Paragraph(
    "Ce choix n'est pas dogmatique : le modele Guardian AI et le futur module Insights sont "
    "deliberement concrets pour fonctionner sans aucun fournisseur d'IA externe. Les modeles de "
    "langage interviennent uniquement en couche d'enrichissement optionnelle : redaction de "
    "appreciations, reformulation de recommandations, resume hebdomadaire parent. Si aucun "
    "fournisseur n'est configure, la plateforme reste entiere avec ses recommandations "
    "deterministes.", corps))

# ===== 2. Architecture cible =====
story.extend(section('2. Architecture cible'))
story.append(Paragraph(
    "L'architecture v3 reste une architecture en quatre couches, volontairement classique pour "
    "etre exploitable par une petite equipe. Le navigateur embarque une application Angular "
    "progressive (manifeste installe, service worker planifie au sprint 8). Le serveur d'application "
    "Spring Boot 3.4 expose une API REST versionnee, authentifiee par JWT courts avec rotation des "
    "jetons de rafraichissement et controle de perimetre sur chaque endpoint. PostgreSQL 17 porte "
    "l'integralite des regles de coherence sous forme de contraintes CHECK et d'index couvrants. "
    "Une couche de fournisseurs externes (paiements, SMS, WhatsApp, courriel) s'intercale via des "
    "adaptateurs, jamais directement depuis les services metier.", corps))
story.append(bloc(
    "<b>Principe directeur :</b> toute nouveaute v3 entre par une migration Flyway additive, un "
    "service isole, un controleur nouveau et ses tests. Aucun endpoint v1 n'est modifie : la "
    "compatibilite des clients existants et la reproductibilite du smoke de 44 verifications "
    "sont des gardes-fous non negociables.", corps))
story.extend(sous_section('2.1 Nouveaux domaines et leur articulation'))
story.append(Paragraph(
    "Cinq domaines s'ajoutent au referentiel existant. La vie scolaire (absences, retards, "
    "evenements de discipline, cahier de texte) alimente a la fois les fiches eleves et les "
    "scores Guardian. La finance (frais, paiements, moyens incluant Mobile Money) fournit les "
    "KPI de recouvrement du tableau de bord et alimentera plus tard les relances automatiques. "
    "La communication (annonces, notifications multicanal) s'appuie sur la messagerie existante "
    "sans la dupliquer. La deliberation reutilise le moteur de bulletins pour produire rangs, "
    "credits et decisions. Enfin Guardian AI consomme les notes et absences pour produire des "
    "scores explicables et des alertes dedupliquees, que le module Insights agregera en vues "
    "decisionnelles.", corps))

# ===== 3. Schema de donnees =====
story.extend(section('3. Schema de base de donnees PostgreSQL'))
story.append(Paragraph(
    "Le referentiel v1.2 comptait quatorze tables. La migration V3__v3_fondations en ajoute "
    "treize sans modifier aucune colonne existante ; la migration V4__demo_v3 peuple ces tables "
    "avec un jeu de demonstration deterministe (setseed), regenerable a l'identique. Les "
    "conventions sont conservees : cles BIGSERIAL, horodatage TIMESTAMPTZ, contraintes CHECK "
    "au niveau base en complement des validations de service, index sur toutes les colonnes de "
    "jointure et de filtrage.", corps))
story.append(tableau([
    ['Table nouvelle', 'Role', 'Contraintes notables'],
    ['absences', 'Absences par demi-journee, motif, justification',
     'INDEX (eleve_id, date_abs) ; justifiee BOOLEAN'],
    ['retards', 'Retards en minutes', 'CHECK minutes 1-240'],
    ['evenements_discipline', 'Sanctions, recompenses, encouragements',
     'CHECK type IN (SANCTION, RECOMPENSE, ENCOURAGEMENT, OBSERVATION)'],
    ['cahier_texte', 'Contenu de seance et devoirs par enseignement',
     'UNIQUE (enseignement_id, periode_id, date_seance)'],
    ['frais_scolarite', 'Echeances par eleve, monnaie configurable',
     'CHECK montant >= 0 ; statut EN_ATTENTE / PARTIEL / PAYE / ANNULE'],
    ['paiements', 'Encaissements avec moyen et reference',
     'CHECK moyen IN (MOBILE_MONEY, VIREMENT, ESPECES, CARTE)'],
    ['annonces', 'Publications de la direction ciblees par role', 'cibles VARCHAR'],
    ['notifications', 'File par utilisateur, canal multiple',
     'CHECK canal IN (APP, EMAIL, SMS, WHATSAPP, PUSH)'],
    ['badges + eleve_badges', 'Gamification eleve', 'PK (eleve_id, badge_id)'],
    ['objectifs_eleve', 'Objectifs et progression par periode', 'CHECK progression 0-100'],
    ['alertes', 'Alertes Guardian dedupliquees',
     'UNIQUE (eleve_id, periode_id, type) ; gravite INFO / VEILLE / CRITIQUE'],
    ['scores_guardian', 'Instantane des trois scores par periode',
     'UNIQUE (eleve_id, periode_id) ; CHECK 0-100'],
    ['deliberations + resultats_deliberation', 'Simulation et validation par classe',
     'UNIQUE (classe_id, periode_id) ; decision ADIS / REDOUBLANT / AJOURNE / EXCLU'],
], [0.22, 0.34, 0.44]))
story.append(Spacer(1, 6))
story.append(Paragraph('Tableau 3 — Tables ajoutees par la migration V3 et leurs garanties.', etiq))
story.append(Paragraph(
    "Deux choix meritent une justification. Les scores Guardian sont historises dans "
    "scores_guardian plutot que calcules a la volee seulement : les tendances du module Insights "
    "et les timelines eleve ont besoin d'un historique, et le recalcul complet reste possible a "
    "tout moment. Les alertes portent une contrainte d'unicite par (eleve, periode, type) : une "
    "nouvelle analyse met a jour le score et les details au lieu d'empiler des doublons, ce qui "
    "garantit une boite d'alertes lisible pour la direction.", corps))

# ===== 4. Modelisation UML =====
story.extend(section('4. Modelisation UML'))
story.append(Paragraph(
    "La modelisation complete est livree sous forme de fichiers Mermaid dans docs/v3/uml/, "
    "rendus nativement par GitHub ; cette section en donne la lecture. Trois vues ont ete "
    "retenues : les cas d'usage par role, la sequence de deliberation et la chaine de traitement "
    "Guardian.", corps))
story.extend(sous_section('4.1 Cas d usage par role'))
story.append(tableau([
    ['Role', 'Cas d usage v3 principaux'],
    ['ADMIN (direction)', 'Consulter le tableau de bord executif ; simuler puis valider une deliberation ; '
     'traiter les alertes Guardian ; publier des annonces ; suivre le recouvrement ; rechercher dans tout l etablissement.'],
    ['PROFESSEUR', 'Saisir le cahier de texte ; consigner absences et discipline ; simuler la deliberation de '
     'ses classes ; rechercher eleves et classes de son perimetre ; recevoir les alertes de ses eleves.'],
    ['PARENT', 'Suivre moyenne, assiduite et comportement de ses enfants ; recevoir le resume hebdomadaire ; '
     'telecharger les bulletins ; echanger avec l equipe pedagogique ; rechercher parmi ses enfants.'],
    ['ELEVE', 'Consulter son planning et ses objectifs ; gagner des badges ; suivre sa progression ; '
     'rechercher dans son propre perimetre.'],
], [0.16, 0.84]))
story.append(Spacer(1, 6))
story.append(Paragraph('Tableau 4 — Cas d usage par role (v3).', etiq))
story.extend(sous_section('4.2 Sequence de deliberation'))
story.append(Paragraph(
    "La direction ouvre la deliberation d une classe pour une periode : le service charge les "
    "eleves puis l ensemble des notes de la periode en une seule requete, regroupe par eleve et "
    "par enseignement, calcule les moyennes matieres puis la moyenne generale sur valeurs brutes, "
    "attribue les rangs avec ex-aequo, porte les credits des matieres validees, applique les "
    "seuils (10,00 admis ; 8,00 redoublant ; 6,00 ajourne) et produit pour chaque eleve un "
    "conseil pedagogique deterministe. La simulation ne persiste rien ; la validation, reservee "
    "a la direction, ecrit la deliberation et ses resultats dans une transaction et journalise "
    "l operation dans audit_log.", corps))
story.extend(sous_section('4.3 Chaine Guardian AI'))
story.append(Paragraph(
    "Une analyse Guardian se declenche a la demande du role (direction, professeur sur son "
    "perimetre, parent sur ses enfants, eleve sur lui-meme) ou par tache planifiee. Le moteur "
    "charge les moyennes des periodes courante et precedente, compte les absences dans les "
    "bornes de la periode, calcule les trois scores par eleve, historise l instantane, met a "
    "jour ou cree les alertes selon la matrice de la section 8, puis restitue la liste triee "
    "par risque decroissant. Chaque alerte embarque sa justification en langue naturelle "
    "simple, ce qui rend la decision verifiable par un humain.", corps))

# ===== 5. User stories =====
story.extend(section('5. User stories'))
story.append(Paragraph(
    "Les stories ci-dessous sont formulees pour etre prises telles quelles dans les sprints 3 a "
    "8. Chacune porte un critere d acceptation verifiable par test automatique ou par la "
    "procedure de smoke.", corps))
story.append(tableau([
    ['ID', 'Story', 'Critere d acceptation'],
    ['US-01', 'En tant que directeur, je vois les KPI de l etablissement pour piloter sans exporter.',
     'Le tableau de bord restitue effectif global, effectif par niveau, taux de reussite, '
     'absenteisme, taux de paiement et alertes ouvertes en moins d une seconde sur 1 000 eleves.'],
    ['US-02', 'En tant que directeur, je simule une deliberation avant de la valider.',
     'La simulation n ecrit rien ; la validation est refusee aux professeurs (403) et persiste '
     'rang, credits et decisions.'],
    ['US-03', 'En tant que directeur, je recois des alertes lisibles par eleve.',
     'Chaque alerte porte type, gravite, score et details ; aucune alerte dupliquee par '
     '(eleve, periode, type).'],
    ['US-04', 'En tant que professeur, je retrouve un eleve en moins de trois frappes.',
     'CTRL+K ouvre la palette ; les resultats sont limites a mon perimetre ; Entree navigue.'],
    ['US-05', 'En tant que professeur, je consigne une absence en dix secondes.',
     'Saisie date, demi-journee, motif ; l eleve concerné voit son compteur assiduite mis a jour.'],
    ['US-06', 'En tant que parent, je recois un resume hebdomadaire de mon enfant.',
     'Moyenne, tendance, absences de la semaine, appreciation ; disponible dans la boite de '
     'notifications et en courriel si configure.'],
    ['US-07', 'En tant que parent, je telecharge le bulletin PDF de mon enfant.',
     'PDF signe electroniquement avec QR code verifiable ; telechargement ZIP par classe cote direction.'],
    ['US-08', 'En tant qu eleve, je vois mes badges et ma progression.',
     'Badges attribues automatiquement selon regles ; progression des objectifs par periode.'],
    ['US-09', 'En tant que directeur, je compare les classes et les annees.',
     'Insights fournit comparaisons par classe, niveau et annee avec intervalle de confiance.'],
    ['US-10', 'En tant que directeur, je suis le recouvrement des frais.',
     'Taux de paiement global et par classe ; liste des impayes ; relances planifiables.'],
], [0.08, 0.38, 0.54]))
story.append(Spacer(1, 6))
story.append(Paragraph('Tableau 5 — User stories priorisees avec critères d acceptation.', etiq))

# ===== 6. Design system v3 =====
story.extend(section('6. Design system v3'))
story.append(Paragraph(
    "Le design system Indigo nuit est conserve et etendu, pas remplace : la palette, la police "
    "Inter, les cartes a coins doux et le mode sombre complet existent et sont testes. La v3 "
    "ajoute trois familles de composants. Les cartes KPI animees presentent un chiffre, une "
    "tendance et une pastille de couleur, avec compte progressif a l apparition. Les skeletons "
    "de chargement remplacent les etats vides pendant les requetes, sur toutes les vues "
    "liste. La palette de verre (glassmorphism) est autorisee sur deux surfaces seulement — "
    "barre superieure et palette de recherche CTRL+K — avec une retrogradation propre : "
    "backdrop-filter est desactive sur les navigateurs qui ne le rendent pas, au profit d un "
    "fond rgba plein.", corps))
story.append(Paragraph(
    "La contrainte mobile-first guide la structure : navigation laterale repliee sous 1024 px, "
    "cibles de toucher de 44 px minimum, tableaux transformes en cartes empilees sous 640 px, "
    "et aucune largeur fixe superieure a la fenetre. Les illustrations restent des SVG inline "
    "sans asset reseau, doubles pour les modes clair et sombre, conformes a la politique de "
    "securite stricte (CSP sans ressources distantes). L accessibilite suit les memes regles "
    "que le reste du produit : contrastes verifiés, focus visible, libelles ARIA sur les "
    "controles iconographiques, navigation clavier complete de la palette de recherche.", corps))
story.append(bloc(
    "<b>Regle d identite :</b> chaque ecran doit etre spectaculaire sans jamais sacrifier la "
    "lisibilite des donnees scolaires. Les animations durent 150 a 250 millisecondes, sont "
    "desactivees sous prefers-reduced-motion, et aucune donnee n apparait sans son libelle.", corps))

# ===== 7. Architecture API =====
story.extend(section('7. Architecture API'))
story.append(Paragraph(
    "L API conserve ses conventions : routes /api/*, erreurs RFC 7807 en francais, pagination "
    "contenu/page/taille/total, controle de perimetre 404 uniforme, journalisation d audit. "
    "Quatre ressources nouvelles sont livrees avec les fondations, et leurs contrats sont "
    "stables.", corps))
story.append(tableau([
    ['Methode et chemin', 'Roles', 'Description'],
    ['GET /api/tableau-de-bord', 'ADMIN',
     'KPI executifs : effectifs, reussite, assiduite, paiement, alertes critiques, tendances par periode.'],
    ['GET /api/deliberations?classeId=&periodeId=', 'ADMIN, PROFESSEUR',
     'Apercu de deliberation calcule a la volee avec resume ADMIS / REDOUBLANT / AJOURNE / EXCLU.'],
    ['POST /api/deliberations/valider?classeId=&periodeId=', 'ADMIN',
     'Validation persistante des resultats, journalisee ; 403 pour un professeur ; 409 sans notes.'],
    ['GET /api/guardian?periodeId=', 'Tous roles (perimetre)',
     'Scores risque / engagement / progression par eleve visible, alertes dedupliquees incluses.'],
    ['GET /api/recherche?q=', 'Tous roles (perimetre)',
     'Recherche globale : eleves, classes, professeurs, parents, notes, paiements, 6 resultats par categorie.'],
], [0.36, 0.16, 0.48]))
story.append(Spacer(1, 6))
story.append(Paragraph('Tableau 6 — Endpoints v3 livres avec les fondations.', etiq))
story.append(Paragraph(
    "Les prochains endpoints suivent le meme gabarit et sont deja schematises dans le contrat "
    "OpenAPI : /api/vie-scolaire (absences et discipline), /api/cahier-texte, /api/frais et "
    "/api/paiements, /api/annonces, /api/notifications, /api/insights/previsions, /api/import. "
    "Chaque ressource respectera la trilogie read scope / write role / audit, et la suite smoke "
    "s etendra d au moins douze verifications au fil des sprints.", corps))

# ===== 8. Guardian AI =====
story.extend(section('8. Modele Guardian AI'))
story.append(Paragraph(
    "Guardian AI est un moteur de surveillance pedagogique deterministe, explicable et testable. "
    "Ce choix est le plus important du dossier : un etablissement scolaire ne peut pas fonder une "
    "decision de suivi d eleve sur une sortie de modele boite noire. Les trois scores sont des "
    "fonctions lineaires bornes de grandeurs observees, chaque alerte embarque sa justification "
    "textuelle, et l ensemble est couvert par des tests a fixtures numeriques.", corps))
story.extend(sous_section('8.1 Formules des scores'))
story.append(bloc(
    "<b>Score de risque</b> = borne(0..100, baisse + niveau + absences)<br/>"
    "avec baisse = min(45 ; max(0 ; moyenne_precedente − moyenne_actuelle) × 3)<br/>"
    "niveau = min(40 ; max(0 ; 10 − moyenne_actuelle) × 4)<br/>"
    "absences = min(30 ; non_justifiees × 3 + justifiees × 1)", corps))
story.append(bloc(
    "<b>Score d engagement</b> = borne(0..100, 100 − non_justifiees × 6 − justifiees × 2 "
    "+ bonus de 10 si progression positive)<br/>"
    "<b>Score de progression</b> = 50 si pas de reference, sinon borne(0..100, "
    "50 + (moyenne_actuelle − moyenne_precedente) × 10)", corps))
story.append(Paragraph(
    "Les poids traduisent des priorites pedagogiques discutables et donc parametrables : une "
    "baisse de cinq points pese autant que dix absences non justifiees ; la composante de niveau "
    "plafonne a quarante points pour qu un eleve faible mais stable ne declenche pas une alerte "
    "aussi forte qu un eleve en chute. Les bornes garantissent un score comparable d une classe a "
    "l autre et d une periode a l autre.", corps))
story.extend(sous_section('8.2 Matrice d alertes'))
story.append(tableau([
    ['Type d alerte', 'Declencheur', 'Gravite', 'Details restitues'],
    ['BAISSE_RESULTATS', 'delta <= −2 points', 'VEILLE',
     'Moyenne actuelle contre precedente, baisse en points.'],
    ['BAISSE_RESULTATS', 'delta <= −4 points', 'CRITIQUE', 'Idem, avec maj du score.'],
    ['ABSENCES', '5 non justifiees ou plus', 'VEILLE', 'Nombre d absences non justifiees.'],
    ['ABSENCES', '10 non justifiees ou plus', 'CRITIQUE', 'Idem.'],
    ['ECHEC', 'moyenne < 8,00', 'CRITIQUE', 'Moyenne generale et seuil.'],
    ['DECROCHAGE', 'risque >= 65 et 3 absences non justifiees et delta <= 0',
     'CRITIQUE', 'Score, cumul baisse et absences, recommandation d entretien famille.'],
], [0.22, 0.34, 0.14, 0.30]))
story.append(Spacer(1, 6))
story.append(Paragraph('Tableau 7 — Matrice d alertes Guardian (deduplication par eleve, periode, type).', etiq))
story.extend(sous_section('8.3 Couche langage naturel optionnelle'))
story.append(Paragraph(
    "Les fournisseurs de modele de langage (OpenAI, Mistral, DeepSeek ou un Llama auto-heberge) "
    "entrent uniquement par un adaptateur PorteIA au sprint 5, avec trois usages cibles : "
    "reformulation des appreciations de bulletin, redaction du resume hebdomadaire parent, et "
    "aide a la formulation des plans d accompagnement. Le contrat est d'une methode unique, les "
    "reponses sont valides puis tronquees, et toute indisponibilite se traduit par l usage de la "
    "recommandation deterministe — jamais par une erreur visible. Aucune donnee nominative "
    "quittera l etablissement sans reglage explicite : l anonymisation par identifiant interne "
    "est le defaut.", corps))

# ===== 9. Scolaria Insights =====
story.extend(section('9. Module Scolaria Insights'))
story.append(Paragraph(
    "Insights est le tableau de bord decisionnel des directions : au dela des KPI du tableau "
    "principal, il repond a des questions de tendance et de comparaison. Trois familles d "
    "analyses sont definies. Les previsions de reussite projettent la moyenne de classe du "
    "trimestre suivant par regression lineaire sur les moyennes trimestrielles historisees, "
    "avec un intervalle de confiance affiche ; une classe sous la trajectoire attendue est "
    "signalee plutot que la moyenne absolue, car un 11,2 stable dans un etablissement a 11,5 "
    "n est pas une alerte. Les analyses financieres croisent frais et paiements pour produire "
    "recouvrement par classe, anciennete des impayes et projection de tresorerie simple. Les "
    "comparaisons croisent classes, niveaux et annees scolaires sur les memes indicateurs que "
    "le tableau de bord.", corps))
story.append(tableau([
    ['Vue Insights', 'Calcul', 'Source de donnees'],
    ['Prevision de reussite par classe',
     'Regression lineaire des moyennes trimestrielles, intervalle a ±1,5 ecart-type',
     'moyennes par eleve et periode (moteur deliberation)'],
    ['Recouvrement et impayes',
     'Somme payee / somme due par classe ; anciennete par tranche 30 / 60 / 90 jours',
     'frais_scolarite, paiements'],
    ['Comparaison de classes',
     'Moyennes, reussite, assiduite, progression cote a cote, ecart a la moyenne du niveau',
     'scores_guardian, deliberations, absences'],
    ['Comparaison d annees',
     'KPI cles par annee scolaire, variation en points',
     'notes, deliberations, frais des annees precedentes'],
], [0.26, 0.40, 0.34]))
story.append(Spacer(1, 6))
story.append(Paragraph('Tableau 8 — Vues decisionnelles du module Insights.', etiq))
story.append(Paragraph(
    "L implementation est planifiee au sprint 5 et repose sur des vues materialisees rafraichies "
    "la nuit des le volume le justifie (section 11). Les endpoints suivent le gabarit existant : "
    "GET /api/insights/previsions?classeId=, GET /api/insights/finances, GET "
    "/api/insights/comparaison?annee=, tous ADMIN.", corps))

# ===== 10. Plan de sprints =====
story.extend(section('10. Plan de developpement par sprints'))
story.append(Paragraph(
    "Le plan est decoupe en huit sprints de deux semaines, chaque sprint livrant du code teste, "
    "une suite verte et une mise a jour du smoke. Les fondations (sprints 1 et 2) sont deja "
    "livrees et verifiees.", corps))
story.append(tableau([
    ['Sprint', 'Contenu', 'Livrables et critere de sortie'],
    ['S1-S2 (fait)', 'Fondations v3 : migrations V3/V4, vie scolaire et finance en base, moteur de '
     'deliberation, Guardian AI, tableau de bord, recherche CTRL+K, manifeste PWA',
     '124 tests backend + 29 frontend verts ; smoke 44/44 ; integration continue verte'],
    ['S3', 'Deliberation : ecran de simulation et validation, historique par classe',
     'UI complete, smoke +6 verifications deliberation'],
    ['S4', 'Profil 360 : fiche eleve enrichie, timeline (notes, absences, discipline, badges)',
     'Fiche unique consultable par role, tests de perimetre'],
    ['S5', 'Scolaria Insights : previsions, comparaisons, analyses financieres ; adaptateur PorteIA',
     'Endpoints ADMIN, vues decisionnelles, fallback IA verifie'],
    ['S6', 'Finance : saisie frais et paiements, relances, annonces et notifications multicanal',
     'Flux complet frais-paiement-relance ; canaux APP et EMAIL actifs'],
    ['S7', 'Import / export : Excel, CSV, JSON avec mapping assiste ; bulletins PDF de masse, QR, ZIP',
     'Import d une classe en moins d une minute ; ZIP par classe telechargeable'],
    ['S8', 'PWA complete : service worker, hors ligne degradé, gamification eleve (badges, objectifs)',
     'Score d audit PWA ; boucle badges-objectifs sans regression'],
], [0.12, 0.44, 0.44]))
story.append(Spacer(1, 6))
story.append(Paragraph('Tableau 9 — Sprints, livrables et criteres de sortie.', etiq))

# ===== 11. Scalabilite =====
story.extend(section('11. Scalabilite vers 100 000 utilisateurs'))
story.append(Paragraph(
    "La cible de 100 000 utilisateurs actifs impose de distinguer ce qui tient par conception et "
    "ce qui demande un travail mesure. Le modele de donnees est deja indexe sur toutes les "
    "jointures ; les lectures couteuses (moyennes, KPI) sont calculees par agregation en memoire "
    "sur des volumes bornes par classe ou par periode, ce qui reste correct jusqu a quelques "
    "milliers de notes par requete. Au-dela, quatre leviers sont planifies dans l ordre de "
    "cout croissant.", corps))
story.append(Paragraph(
    "Premier levier, purement applicatif : pagination systematique deja en place et requetes "
    "groupées (une seule requete de notes par periode plutot que par eleve). Deuxieme levier, "
    "cache : memoire applicative Caffeine pour le referentiel quasi statique (classes, matieres, "
    "periodes) avec invalidation a l ecriture, et vues materialisees pour les KPI et Insights, "
    "rafraichies la nuit puis a la demande au fil des sprints. Troisieme levier, partitionnement "
    "des tables a croissance lineaire (notes, absences, notifications, audit_log) par annee "
    "scolaire, transparent pour les requetes grace aux contraintes de periode. Quatrieme levier, "
    "infrastructure : lecture sur replique PostgreSQL pour les rapports, CDN pour le bundle "
    "frontend, et separateur de trafic au niveau nginx deja livre. Chaque etape est mesurable "
    "par les metriques Actuator exposes aux administrateurs.", corps))
story.append(bloc(
    "<b>Seuils de declenchement retenus :</b> vues materialisees des 50 etablissements ou 5 000 "
    "eleves ; partitionnement des 2 millions de notes ; replique de lecture des 10 000 "
    "utilisateurs actifs quotidiens. En dessous de ces seuils, la simplicite prime : une seule "
    "instance compose doit suffire a la majorite des etablissements cibles.", corps))

# ===== 12. Livre vs planifie =====
story.extend(section('12. Livrable du jour et traçabilite'))
story.append(Paragraph(
    "Ce dossier accompagne une livraison reelle, verifiee par les suites de tests. Le tableau "
    "final met en correspondance les quinze livrables attendus du brief avec leur etat exact, "
    "pour eviter toute ambiguite entre conception et implementation.", corps))
story.append(tableau([
    ['Livrable demande', 'Etat', 'Ou le trouver'],
    ['1. Architecture complete', 'Livre', 'Section 2 de ce dossier ; code backend/fr.scolaria'],
    ['2. Schema PostgreSQL', 'Livre', 'Migration V3__v3_fondations.sql (13 tables) ; section 3'],
    ['3. Diagrammes UML', 'Livre', 'docs/v3/uml/*.mmd (Mermaid, rendu GitHub) ; section 4'],
    ['4. User stories', 'Livre', 'Section 5 (10 stories avec criteres)'],
    ['5. Wireframes modernes', 'Partiel', 'Design system documente (section 6) ; maquettes UI au sprint 3'],
    ['6. Design system complet', 'Livre etendu', 'Indigo nuit + glassmorphism cadre ; styles.css'],
    ['7. Composants detailles', 'Livre (Angular)', 'recherche-rapide, shell, cartes KPI ; brief React reinterprete'],
    ['8. Architecture API', 'Livre', 'Section 7 ; contrat OpenAPI a mettre a jour au sprint 3'],
    ['9. Plan par sprints', 'Livre', 'Section 10 (8 sprints, criteres de sortie)'],
    ['12. Modele Guardian AI', 'Livre et implémente', 'Section 8 ; GuardianService + tests a fixtures'],
    ['13. Maquettes UI premium', 'Partiel', 'Palette CTRL+K et cartes KPI livrees ; reste au fil des sprints'],
    ['14. Dashboard administrateur nouvelle generation', 'Backend livre', 'KPI et alertes servis ; UI complete au sprint 3-5'],
    ['15. Strategie 100 000+ utilisateurs', 'Livre', 'Section 11 avec seuils de declenchement'],
    ['+ Scolaria Insights', 'Concu', 'Section 9 ; implementation sprint 5'],
], [0.34, 0.18, 0.48]))
story.append(Spacer(1, 6))
story.append(Paragraph('Tableau 10 — Correspondance des livrables demandes avec la livraison reelle.', etiq))
story.append(Paragraph(
    "Deux decisions restent ouvertes et meriteront un arbitrage avec la direction du produit. "
    "La monnaie et le calendrier de facturation des frais seront parametres par etablissement : "
    "le seed de demonstration utilise l euro, mais les tables sont pretes pour le franc CFA et "
    "les passerelles Mobile Money. Ensuite, le perimetre exact de la gamification eleve sera "
    "cale sur une experimentation au sprint 8 pour eviter une competition declive entre "
    "eleves : les badges valorisent l assiduite, la participation et le progres, jamais le "
    "classement brut.", corps))

# ---------- Construction ----------
doc = TocDocTemplate(
    '/home/z/my-project/scripts/dossier-v3/corps.pdf', pagesize=A4,
    leftMargin=0.9 * inch, rightMargin=0.9 * inch,
    topMargin=0.85 * inch, bottomMargin=0.85 * inch,
    title="Scolaria v3.0 — Dossier de conception et d'integration",
    author='Z.ai')
doc.multiBuild(story, onFirstPage=pied_de_page, onLaterPages=pied_de_page)
print('CORPS_OK')

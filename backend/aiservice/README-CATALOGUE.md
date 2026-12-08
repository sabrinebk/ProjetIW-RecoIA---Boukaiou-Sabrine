# Importer et synchroniser le catalogue RecoIA

Le catalogue officiel est MySQL, géré exclusivement par Bookservice. Les fichiers JSON/NPY du service IA sont des fichiers de travail pour le calcul des embeddings, pas la base métier.

## 1. Préparer un catalogue de départ

Le script `scripts/prepare_goodreads.py` attend ces fichiers dans `data/raw/`:
- `goodreads_books.json.gz`
- `goodreads_book_genres_initial.json.gz`
- `goodreads_book_authors.json.gz`
- `goodreads_interactions.csv`
- `book_id_map.csv`

Ces fichiers proviennent du jeu de données Goodreads public utilisé dans le projet. Téléchargez-les depuis la source de dataset indiquée dans la documentation du projet et respectez ses conditions d'utilisation. Ne mettez pas les archives de données dans Git.

Depuis `backend/aiservice`:
```powershell
python -m pip install -r requirements.txt
python scripts/prepare_goodreads.py --max-books 500 --max-interactions 500
python scripts/export_catalog_for_bookservice.py
```

## 2. Importer les livres dans MySQL via Bookservice

Démarrez MySQL, Discovery, Config Server, Bookservice et API Gateway. Le contrôleur d'import existe sur Bookservice: `POST /api/books/import` (multipart, champ `file`).

Via PowerShell, depuis la racine du dépôt:
```powershell
$uri = "http://localhost:8080/api/v1/books/import"
$form = @{ file = Get-Item ".\backend\aiservice\data\processed\bookservice_import.csv" }
Invoke-RestMethod -Method Post -Uri $uri -Form $form
```

Si votre configuration Gateway utilise encore le préfixe historique, faites l'import directement sur `http://localhost:8082/api/books/import`. La réponse indique imported/rejected et les erreurs par ligne. Vérifiez ensuite le catalogue avec:
```powershell
Invoke-RestMethod "http://localhost:8082/api/books?page=0&size=5"
```

## 3. Synchroniser la base vers le modèle IA

Après import (et à chaque mise à jour du catalogue):
```powershell
python scripts/sync_catalog_from_bookservice.py
python scripts/train_model.py
```
Redémarrez le service IA ou appelez `POST http://localhost:8000/api/v1/model/reload`.

Le modèle IA utilise les IDs MySQL `bookId`, convertis en chaînes dans son catalogue. Les recommandations renvoient donc des IDs qui correspondent aux livres persistés dans Bookservice.

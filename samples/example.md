# Pele in the Markdown preview

```mermaid
sequenceDiagram
  Editor->>Preview: text changed
  Preview->>Pele: mount / update
  Pele-->>Preview: SVG
```

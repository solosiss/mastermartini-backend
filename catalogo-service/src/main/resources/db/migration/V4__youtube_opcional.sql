-- Las lecciones con video propio no tienen video de YouTube.
ALTER TABLE leccion MODIFY youtube_id VARCHAR(20) NULL;

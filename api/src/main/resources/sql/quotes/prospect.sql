SELECT owner_id, assistant_id, line_of_interest FROM prospects
WHERE id = :id AND deleted_at IS NULL FOR SHARE

AND (:line = '' OR p.line_of_interest = :line)
AND (:q = '' OR strpos(lower(p.full_name), lower(:q)) > 0 OR strpos(lower(coalesce(p.email, '')), lower(:q)) > 0
      OR strpos(p.line_of_interest, lower(:q)) > 0 OR p.line_of_interest IN (:matchingLines) OR (:digits <> '' AND strpos(p.phone, :digits) > 0))
AND (:stage = '' OR p.status = :stage)

UPDATE prospects SET full_name = :name, phone = :phone, email = :email, company = :company,
  line_of_interest = :line, source = :source, duplicate_override = duplicate_override OR :override,
  version = version + 1, updated_at = now() WHERE id = :id

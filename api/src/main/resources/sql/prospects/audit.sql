INSERT INTO audit_log (actor_id,target_id,target_type,action,old_value,new_value)
VALUES (:actor,:id,'prospect',:action,cast(:old AS jsonb),cast(:new AS jsonb))

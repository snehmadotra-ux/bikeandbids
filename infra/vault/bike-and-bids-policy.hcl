# Least-privilege ACL policy for the Bike & Bids Spring Boot backend.
# In production, bind this policy to an AppRole or workload identity token.

path "transit/encrypt/bikefax-pii" {
  capabilities = ["update"]
}

path "transit/decrypt/bikefax-pii" {
  capabilities = ["update"]
}

path "secret/data/bike-and-bids-backend" {
  capabilities = ["read"]
}

path "secret/data/bike-and-bids-backend/*" {
  capabilities = ["read"]
}

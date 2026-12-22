## Spec fields

### Summary 
Add new account record as account manager
### Actors / permissions
- Any user with `identity:write` permission can call API
- On UI controls Is disabled for non `identity:write` permission

### API contract
POST `/api/v1/accounts`
Auth mandatory

#### Body
- `login`
- `password`
- `email`
- `name`
- `surname`

#### Responses
- `201` - account created, returns the created account (`id`, `login`, `name`, `surname`, `email`, `created_at`) — excludes `password_hash`
- `400` - validation not passed
- `401` - caller is unauthorized
- `403` - caller does not have permission
- `409` - username or email is exist
- `500` - server failed to handle request

### Data model
- `login` - mandatory, unique, not blank, length: 5 - 32
- `password` - mandatory, length: 8-64, complexity: letter and a digit are required
- `email` - unique, valid email if passed
- `name` - length: 255 max
- `surname` - length: 255 max

### Business rules
- validate data model
- identify caller and set `created_by`, and `updated_by`
- password is hashed with existing bcrypt implementation
- assign `ReadOnly` role for this account
- refresh accounts list if user created from

### UI
- Create if not exist `+` menu button with list of things that could be created in the cms. Place it after home button list
- Place into `+` `Користувач` button
- Place `Створити` button top of accounts list page right aligment
- Create UI popup screen with inputs according to data model that handles account creation, validation, error responses
- Shape it as label and input table
import model.User
import controllers.{UserController, CreateUserRequest, UpdateUserRequest, UpdateUserPartialRequest}
import exceptions.{NotFoundException, BadRequestException}

class UserControllerSuite extends munit.FunSuite:

  override def beforeEach(context: BeforeEach): Unit = {
    User.deleteAll()
  }

  // GET /user/:id
  test("getUserById should fail for non-existent user"):
    intercept[NotFoundException]:
      UserController.getUserById(999)

  test("getUserById should return user for existing user"):
    val req = CreateUserRequest("John Doe", "john@example.com", "password123")
    UserController.createUser(req)
    val allUsers = UserController.getAllUser()
    val userOpt = allUsers.find(_.name == "John Doe")
    assert(userOpt.isDefined)
    val result = UserController.getUserById(userOpt.get.id)
    assertEquals(result.name, "John Doe")
    assertEquals(result.email, "john@example.com")

  // GET /user/all
  test("getAllUser should return empty list initially"):
    val result = UserController.getAllUser()
    assertEquals(result.length, 0)

  test("getAllUser should return all created users"):
    UserController.createUser(CreateUserRequest("Alice", "alice@example.com", "pass12345"))
    UserController.createUser(CreateUserRequest("Bob", "bob@example.com", "pass12345"))
    val result = UserController.getAllUser()
    assertEquals(result.length, 2)
    assert(result.map(_.name).contains("Alice"))
    assert(result.map(_.name).contains("Bob"))

  // POST /user
  test("createUser should successfully create a user with valid data"):
    val req = CreateUserRequest("Jane Doe", "jane@example.com", "securepass123")
    val result = UserController.createUser(req)
    assertEquals(result.name, "Jane Doe")
    assertEquals(result.email, "jane@example.com")
    assert(result.id > 0)

  test("createUser should fail with empty name"):
    val req = CreateUserRequest("", "test@example.com", "password123")
    val ex = intercept[BadRequestException]:
      UserController.createUser(req)
    assert(ex.getMessage.contains("Name cannot be empty"))

  test("createUser should fail with short name"):
    val req = CreateUserRequest("J", "test@example.com", "password123")
    val ex = intercept[BadRequestException]:
      UserController.createUser(req)
    assert(ex.getMessage.contains("Name must be at least 2 characters"))

  test("createUser should fail with invalid email"):
    val req = CreateUserRequest("John Doe", "invalidemail.com", "password123")
    intercept[BadRequestException]:
      UserController.createUser(req)

  test("createUser should fail with short password"):
    val req = CreateUserRequest("John Doe", "john@example.com", "short")
    val ex = intercept[BadRequestException]:
      UserController.createUser(req)
    assert(ex.getMessage.contains("Password must be at least 8 characters"))

  // PATCH /user/:id
  test("updateUserPartially should update name only"):
    val req = CreateUserRequest("Original", "original@example.com", "password123")
    UserController.createUser(req)
    val userOpt = UserController.getAllUser().find(_.name == "Original")
    assert(userOpt.isDefined)
    val patchReq = UpdateUserPartialRequest(Some("Updated"), None)
    val result = UserController.updateUserPartially(userOpt.get.id, patchReq)
    assertEquals(result.name, "Updated")
    assertEquals(result.email, "original@example.com")

  test("updateUserPartially should update email only"):
    val req = CreateUserRequest("John", "john@example.com", "password123")
    UserController.createUser(req)
    val userOpt = UserController.getAllUser().find(_.name == "John")
    assert(userOpt.isDefined)
    val patchReq = UpdateUserPartialRequest(None, Some("john.newemail@example.com"))
    val result = UserController.updateUserPartially(userOpt.get.id, patchReq)
    assertEquals(result.email, "john.newemail@example.com")
    assertEquals(result.name, "John")

  test("updateUserPartially should update both name and email"):
    val req = CreateUserRequest("Original", "original@example.com", "password123")
    UserController.createUser(req)
    val userOpt = UserController.getAllUser().find(_.name == "Original")
    assert(userOpt.isDefined)
    val patchReq = UpdateUserPartialRequest(Some("NewName"), Some("new@example.com"))
    val result = UserController.updateUserPartially(userOpt.get.id, patchReq)
    assertEquals(result.name, "NewName")
    assertEquals(result.email, "new@example.com")

  test("updateUserPartially should fail if no fields provided"):
    val req = CreateUserRequest("John", "john@example.com", "password123")
    UserController.createUser(req)
    val userOpt = UserController.getAllUser().find(_.name == "John")
    assert(userOpt.isDefined)
    val patchReq = UpdateUserPartialRequest(None, None)
    intercept[BadRequestException]:
      UserController.updateUserPartially(userOpt.get.id, patchReq)

  test("updateUserPartially should fail for non-existent user"):
    val patchReq = UpdateUserPartialRequest(Some("NewName"), None)
    intercept[BadRequestException]:
      UserController.updateUserPartially(999, patchReq)

  // PUT /user/:id
  test("updateUser should successfully replace a user"):
    val req = CreateUserRequest("Original", "original@example.com", "password123")
    UserController.createUser(req)
    val userOpt = UserController.getAllUser().find(_.name == "Original")
    assert(userOpt.isDefined)
    val putReq = UpdateUserRequest("Updated", "updated@example.com", "newpassword456")
    val result = UserController.updateUser(userOpt.get.id, putReq)
    assertEquals(result.name, "Updated")
    assertEquals(result.email, "updated@example.com")

  test("updateUser should fail with invalid data"):
    val req = CreateUserRequest("John", "john@example.com", "password123")
    UserController.createUser(req)
    val userOpt = UserController.getAllUser().find(_.name == "John")
    assert(userOpt.isDefined)
    val putReq = UpdateUserRequest("", "invalid", "short")
    intercept[BadRequestException]:
      UserController.
        updateUser(userOpt.get.id, putReq)

  test("updateUser should fail for non-existent user"):
    val putReq = UpdateUserRequest("John", "john@example.com", "password123")
    intercept[BadRequestException]:
      UserController.updateUser(999, putReq)

  // DELETE /user/:id
  test("deleteUser should successfully delete a user"):
    val req = CreateUserRequest("ToDelete", "todelete@example.com", "password123")
    UserController.createUser(req)
    val userOpt = UserController.getAllUser().find(_.name == "ToDelete")
    assert(userOpt.isDefined)
    val result = UserController.deleteUser(userOpt.get.id)
    assert(result("message").toString.contains("deleted successfully"))
    assert(result("id") == userOpt.get.id)
    intercept[NotFoundException]:
      UserController.getUserById(userOpt.get.id)

  test("deleteUser should fail for non-existent user"):
    intercept[NotFoundException]:
      UserController.deleteUser(999)

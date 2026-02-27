import model.Task
import controllers.{TaskController, CreateTaskRequest, UpdateTaskRequest}
import exceptions.{NotFoundException, BadRequestException}

class TaskControllerSuite extends munit.FunSuite:

  override def beforeEach(context: BeforeEach): Unit = {
    Task.deleteAll()
  }

  // GET /task/:id
  test("getTaskById should fail for non-existent task"):
    intercept[NotFoundException]:
      TaskController.getTaskById(999)

  test("getTaskById should return task for existing task"):
    val req = CreateTaskRequest("Write tests", "Create comprehensive test suite", 1L)
    TaskController.createTask(req)
    val tasks = TaskController.getTasksByOwner(1L)
    val taskOpt = tasks.find(_.title == "Write tests")
    assert(taskOpt.isDefined)
    val result = TaskController.getTaskById(taskOpt.get.id)
    assertEquals(result.title, "Write tests")
    assertEquals(result.body, "Create comprehensive test suite")
    assertEquals(result.ownerId, 1L)

  // GET /tasks/owner/:ownerId
  test("getTasksByOwner should return empty list for owner with no tasks"):
    val result = TaskController.getTasksByOwner(1L)
    assertEquals(result.length, 0)

  test("getTasksByOwner should return all tasks for an owner"):
    TaskController.createTask(CreateTaskRequest("Task 1", "body 1", 1L))
    TaskController.createTask(CreateTaskRequest("Task 2", "body 2", 1L))
    TaskController.createTask(CreateTaskRequest("Task 3", "body 3", 2L))
    val result = TaskController.getTasksByOwner(1L)
    assertEquals(result.length, 2)
    assert(result.map(_.title).contains("Task 1"))
    assert(result.map(_.title).contains("Task 2"))

  test("getTasksByOwner should not return tasks from other owners"):
    TaskController.createTask(CreateTaskRequest("Task A", "body A", 1L))
    TaskController.createTask(CreateTaskRequest("Task B", "body B", 2L))
    val result = TaskController.getTasksByOwner(1L)
    assertEquals(result.length, 1)
    assertEquals(result.head.title, "Task A")

  // GET /tasks/owner/:ownerId/completed/:isCompleted
  test("getTasksByOwnerAndCompletion should return empty list when no matching tasks"):
    val result = TaskController.getTasksByOwnerAndCompletion(1L, true)
    assertEquals(result.length, 0)

  test("getTasksByOwnerAndCompletion should return only incomplete tasks"):
    TaskController.createTask(CreateTaskRequest("Task 1", "body 1", 1L))
    TaskController.createTask(CreateTaskRequest("Task 2", "body 2", 1L))
    val result = TaskController.getTasksByOwnerAndCompletion(1L, false)
    assertEquals(result.length, 2)

  test("getTasksByOwnerAndCompletion should return only completed tasks after toggling"):
    val req = CreateTaskRequest("Task 1", "body 1", 1L)
    TaskController.createTask(req)
    val taskOpt = TaskController.getTasksByOwner(1L).find(_.title == "Task 1")
    assert(taskOpt.isDefined)
    TaskController.toggleTaskCompletion(taskOpt.get.id)
    val result = TaskController.getTasksByOwnerAndCompletion(1L, true)
    assertEquals(result.length, 1)
    assertEquals(result.head.title, "Task 1")

  test("getTasksByOwnerAndCompletion should filter by owner"):
    TaskController.createTask(CreateTaskRequest("Task 1", "body 1", 1L))
    TaskController.createTask(CreateTaskRequest("Task 2", "body 2", 2L))
    val result = TaskController.getTasksByOwnerAndCompletion(1L, false)
    assertEquals(result.length, 1)
    assertEquals(result.head.ownerId, 1L)

  // POST /task
  test("createTask should successfully create a task with valid data"):
    val req = CreateTaskRequest("New Task", "Task description", 1L)
    val result = TaskController.createTask(req)
    assertEquals(result.title, "New Task")
    assertEquals(result.body, "Task description")
    assertEquals(result.ownerId, 1L)
    assert(result.id > 0)

  test("createTask should fail with empty title"):
    val req = CreateTaskRequest("", "Task description", 1L)
    val ex = intercept[BadRequestException]:
      TaskController.createTask(req)
    assert(ex.getMessage.contains("Title or Body cannot be empty"))

  test("createTask should fail with short title"):
    val req = CreateTaskRequest("T", "Task description", 1L)
    val ex = intercept[BadRequestException]:
      TaskController.createTask(req)
    assert(ex.getMessage.contains("Title or Body must be at least 2 characters"))

  test("createTask should fail with empty body"):
    val req = CreateTaskRequest("Task Title", "", 1L)
    intercept[BadRequestException]:
      TaskController.createTask(req)

  test("createTask should fail with short body"):
    val req = CreateTaskRequest("Task Title", "B", 1L)
    intercept[BadRequestException]:
      TaskController.createTask(req)

  // PATCH /task/:id
  test("updateTask should successfully update task title and body"):
    val req = CreateTaskRequest("Original Title", "Original body", 1L)
    TaskController.createTask(req)
    val taskOpt = TaskController.getTasksByOwner(1L).find(_.title == "Original Title")
    assert(taskOpt.isDefined)
    val updateReq = UpdateTaskRequest("Updated Title", "Updated body")
    val result = TaskController.updateTask(taskOpt.get.id, updateReq)
    assertEquals(result.title, "Updated Title")
    assertEquals(result.body, "Updated body")

  test("updateTask should fail with invalid data"):
    val req = CreateTaskRequest("Task", "Task description", 1L)
    TaskController.createTask(req)
    val taskOpt = TaskController.getTasksByOwner(1L).find(_.title == "Task")
    assert(taskOpt.isDefined)
    val updateReq = UpdateTaskRequest("", "")
    intercept[BadRequestException]:
      TaskController.updateTask(taskOpt.get.id, updateReq)

  test("updateTask should fail for non-existent task"):
    val updateReq = UpdateTaskRequest("Title", "Body")
    intercept[BadRequestException]:
      TaskController.updateTask(999L, updateReq)

  // PATCH /task/:id/toggle
  test("toggleTaskCompletion should mark incomplete task as completed"):
    val req = CreateTaskRequest("Task", "Description", 1L)
    TaskController.createTask(req)
    val taskOpt = TaskController.getTasksByOwner(1L).find(_.title == "Task")
    assert(taskOpt.isDefined)
    val result = TaskController.toggleTaskCompletion(taskOpt.get.id)
    assert(result.isCompleted)

  test("toggleTaskCompletion should mark completed task as incomplete"):
    val req = CreateTaskRequest("Task", "Description", 1L)
    TaskController.createTask(req)
    val taskOpt = TaskController.getTasksByOwner(1L).find(_.title == "Task")
    assert(taskOpt.isDefined)
    TaskController.toggleTaskCompletion(taskOpt.get.id)
    val result = TaskController.toggleTaskCompletion(taskOpt.get.id)
    assert(!result.isCompleted)

  test("toggleTaskCompletion should fail for non-existent task"):
    intercept[BadRequestException]:
      TaskController.toggleTaskCompletion(999L)

  // DELETE /task/:id
  test("deleteTask should successfully delete a task"):
    val req = CreateTaskRequest("Task to Delete", "Description", 1L)
    TaskController.createTask(req)
    val taskOpt = TaskController.getTasksByOwner(1L).find(_.title == "Task to Delete")
    assert(taskOpt.isDefined)
    val result = TaskController.deleteTask(taskOpt.get.id)
    assert(result("message").toString.contains("deleted successfully"))
    assert(result("id") == taskOpt.get.id)
    intercept[NotFoundException]:
      TaskController.getTaskById(taskOpt.get.id)

  test("deleteTask should fail for non-existent task"):
    intercept[NotFoundException]:
      TaskController.deleteTask(999L)

  // DELETE /tasks/owner/:ownerId
  test("deleteTasksByOwner should delete all tasks for an owner"):
    TaskController.createTask(CreateTaskRequest("Task 1", "body 1", 1L))
    TaskController.createTask(CreateTaskRequest("Task 2", "body 2", 1L))
    TaskController.createTask(CreateTaskRequest("Task 3", "body 3", 2L))
    val result = TaskController.deleteTasksByOwner(1L)
    assertEquals(result("deletedCount"), 2)
    assertEquals(TaskController.getTasksByOwner(1L).length, 0)
    assertEquals(TaskController.getTasksByOwner(2L).length, 1)

  test("deleteTasksByOwner should return 0 for owner with no tasks"):
    val result = TaskController.deleteTasksByOwner(1L)
    assertEquals(result("deletedCount"), 0)

  // DELETE /tasks/owner/:ownerId/completed/:isCompleted
  test("deleteTasksByOwnerAndCompletion should delete only completed tasks"):
    val req1 = CreateTaskRequest("Task 1", "body 1", 1L)
    val req2 = CreateTaskRequest("Task 2", "body 2", 1L)
    TaskController.createTask(req1)
    TaskController.createTask(req2)
    val taskOpt = TaskController.getTasksByOwner(1L).find(_.title == "Task 1")
    assert(taskOpt.isDefined)
    TaskController.toggleTaskCompletion(taskOpt.get.id)
    val result = TaskController.deleteTasksByOwnerAndCompletion(1L, true)
    assertEquals(result("deletedCount"), 1)
    assert(result("message").toString.contains("completed"))

  test("deleteTasksByOwnerAndCompletion should delete only incomplete tasks"):
    TaskController.createTask(CreateTaskRequest("Task 1", "body 1", 1L))
    TaskController.createTask(CreateTaskRequest("Task 2", "body 2", 1L))
    val result = TaskController.deleteTasksByOwnerAndCompletion(1L, false)
    assertEquals(result("deletedCount"), 2)
    assert(result("message").toString.contains("incomplete"))

  test("deleteTasksByOwnerAndCompletion should return 0 when no matching tasks"):
    TaskController.createTask(CreateTaskRequest("Task 1", "body 1", 1L))
    val result = TaskController.deleteTasksByOwnerAndCompletion(1L, true)
    assertEquals(result("deletedCount"), 0)
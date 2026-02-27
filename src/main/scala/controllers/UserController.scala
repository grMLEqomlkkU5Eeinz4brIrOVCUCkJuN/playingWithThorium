package controllers

import com.linecorp.armeria.server.annotation.{Get, Post, Patch, Put, Delete, Param}
import model.User
import cats.data.Validated.{Invalid, Valid}
import exceptions.{NotFoundException, BadRequestException}

// Request body case classes, to be honest, I have no idea if this is the right way to approach this problem of if this deserves a proper DTO, but I seem to see this online as the "armeria way"
case class CreateUserRequest(name: String, email: String, password: String)
case class UpdateUserRequest(name: String, email: String, password: String)
case class UpdateUserPartialRequest(name: Option[String], email: Option[String])

object UserController {
  @Get("/user/:id")
  def getUserById(@Param id: Long): User = {
    User.findById(id).getOrElse(throw new NotFoundException(s"User with id $id not found"))
  }

  @Get("/user/all")
  def getAllUser(): List[User] = {
    // strange thing: no need for parenthesis here, if method is defined without Uniform Access Principle, I kept it like this instead of adding () to the User object since this is a learning project
    User.getAll
  }

  @Post("/user")
  def createUser(req: CreateUserRequest): User = {
    // Generate a simple ID based on current timestamp + hashCode
    val id = (System.currentTimeMillis() + req.name.hashCode).abs
    User.create(id, req.name, req.email, req.password) match {
      case Valid(user) =>
        User.save(user)
        user
      case Invalid(errors) =>
        throw new BadRequestException(errors.mkString(", "))
    }
  }

  @Patch("/user/:id")
  def updateUserPartially(@Param id: Long, req: UpdateUserPartialRequest): User = {
    (req.name, req.email) match {
      case (Some(name), Some(email)) =>
        User.updateUserWithoutPassword(id, name, email) match {
          case Valid(user) => user
          case Invalid(errors) =>
            throw new BadRequestException(errors.mkString(", "))
        }
      case (Some(name), None) =>
        User.updateName(id, name) match {
          case Valid(user) => user
          case Invalid(errors) =>
            throw new BadRequestException(errors.mkString(", "))
        }
      case (None, Some(email)) =>
        User.updateEmail(id, email) match {
          case Valid(user) => user
          case Invalid(errors) =>
            throw new BadRequestException(errors.mkString(", "))
        }
      case (None, None) =>
        throw new BadRequestException("No fields to update provided")
    }
  }

  @Put("/user/:id")
  def updateUser(@Param id: Long, req: UpdateUserRequest): User = {
    User.updateUser(id, req.name, req.email, req.password) match {
      case Valid(user) => user
      case Invalid(errors) =>
        throw new BadRequestException(errors.mkString(", "))
    }
  }

  @Delete("/user/:id")
  def deleteUser(@Param id: Long): Map[String, Any] = {
    if (User.delete(id)) {
      Map("message" -> s"User with id $id deleted successfully", "id" -> id)
    } else {
      throw new NotFoundException(s"User with id $id not found")
    }
  }
}

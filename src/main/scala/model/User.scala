package model

import cats.data.Validated
import cats.data.Validated.{Invalid, Valid}
import cats.implicits.*
import org.mindrot.jbcrypt.BCrypt

case class User(
                 id: Long,
                 name: String,
                 email: String,
                 passwordHash: String,
                 createdAt: Long = System.currentTimeMillis(),
                 updatedAt: Long = System.currentTimeMillis()
               ) {

  def displayName: String = s"$name <$email>"

  def isEmailValid: Boolean = email.contains("@") && email.contains(".")

  def verifyPassword(plainPassword: String): Boolean = {
    BCrypt.checkpw(plainPassword, passwordHash)
  }

  def updateName(newName: String): User = {
    this.copy(name = newName, updatedAt = System.currentTimeMillis())
  }

  def createdAtFormatted: String = {
    new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
      .format(new java.util.Date(createdAt))
  }
}

// side note, something I learnt while working on an in memory version:
// arrays are mutable and fixed size, while lists are immutable and represents a linked list

object User {
  type ValidationResult[A] = Validated[List[String], A]
  // Holding users in memory
  private var users: scala.collection.mutable.Map[Long, User] = scala.collection.mutable.Map()

  private def validateName(name: String): ValidationResult[String] = {
    if (name.isBlank) Invalid(List("Name cannot be empty"))
    else if (name.length < 2) Invalid(List("Name must be at least 2 characters"))
    else Valid(name)
  }

  private def validateEmail(email: String): ValidationResult[String] = {
    if (email.isBlank) Invalid(List("Email cannot be empty"))
    else if (!email.contains("@")) Invalid(List("Email must contain @"))
    else if (!email.contains(".")) Invalid(List("Email must contain a domain"))
    else Valid(email)
  }

  private def validatePassword(password: String): ValidationResult[String] = {
    if (password.isBlank) Invalid(List("Password cannot be empty"))
    else if (password.length < 8) Invalid(List("Password must be at least 8 characters"))
    else Valid(hashPassword(password))
  }

  // random, but on https://github.com/t3hnar/scala-bcrypt, they use the word encrypt instead of hash, which is curious since we should not want to encrypt passwords in the context of bcrypt
  private def hashPassword(password: String): String = {
    BCrypt.hashpw(password, BCrypt.gensalt())
  }

  def create(id: Long, name: String, email: String, password: String): ValidationResult[User] = {
    (
      validateName(name),
      validateEmail(email),
      validatePassword(password)
    ).mapN((validName, validEmail, validPassword) =>
      User(id, validName, validEmail, validPassword)
    )
  }

  def save(user: User): Unit = {
    users(user.id) = user
  }
  
  // https://docs.scala-lang.org/scala3/book/fp-functional-error-handling.html, interesting approach on some, none and options
  def findById(id: Long): Option[User] = {
    users.get(id)
  }

  def findByEmail(email: String): Option[User] = {
    users.values.find(_.email == email)
  }

  def getAll: List[User] = {
    users.values.toList
  }

  def updateName(id: Long, newName: String): ValidationResult[User] = {
    validateName(newName).andThen { validName =>
      users.get(id) match {
        case Some(user) =>
          val updatedUser = user.copy(name = validName, updatedAt = System.currentTimeMillis())
          users(id) = updatedUser
          Valid(updatedUser)
        case None =>
          Invalid(List(s"User with id $id not found"))
      }
    }
  }

  def updateEmail(id: Long, newEmail: String): ValidationResult[User] = {
    validateEmail(newEmail).andThen { validEmail =>
      users.get(id) match {
        case Some(user) =>
          val updatedUser = user.copy(email = validEmail, updatedAt = System.currentTimeMillis())
          users(id) = updatedUser
          Valid(updatedUser)
        case None =>
          Invalid(List(s"User with id $id not found"))
      }
    }
  }

  def updatePassword(id: Long, newPassword: String): ValidationResult[User] = {
    validatePassword(newPassword).andThen { validPasswordHash =>
      users.get(id) match {
        case Some(user) =>
          val updatedUser = user.copy(passwordHash = validPasswordHash, updatedAt = System.currentTimeMillis())
          users(id) = updatedUser
          Valid(updatedUser)
        case None =>
          Invalid(List(s"User with id $id not found"))
      }
    }
  }

  def updateUser(id: Long, newName: String, newEmail: String, newPassword: String): ValidationResult[User] = {
    (
      validateName(newName),
      validateEmail(newEmail),
      validatePassword(newPassword)
    ).mapN((validName, validEmail, validPassword) => (validName, validEmail, validPassword)).andThen { case (validName, validEmail, validPassword) =>
      users.get(id) match {
        case Some(user) =>
          val updatedUser = user.copy(name = validName, email = validEmail, passwordHash = validPassword, updatedAt = System.currentTimeMillis())
          users(id) = updatedUser
          Valid(updatedUser)
        case None =>
          Invalid(List(s"User with id $id not found"))
      }
    }
  }

  def updateUserWithoutPassword(id: Long, newName: String, newEmail: String): ValidationResult[User] = {
    (
      validateName(newName),
      validateEmail(newEmail)
    ).mapN((validName, validEmail) => (validName, validEmail)).andThen { case (validName, validEmail) =>
      users.get(id) match {
        case Some(user) =>
          val updatedUser = user.copy(name = validName, email = validEmail, updatedAt = System.currentTimeMillis())
          users(id) = updatedUser
          Valid(updatedUser)
        case None =>
          Invalid(List(s"User with id $id not found"))
      }
    }
  }

  def delete(id: Long): Boolean = {
    users.remove(id).isDefined
  }

  def deleteAll(): Unit = {
    users.clear()
  }
}
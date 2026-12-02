# 🚌 Bus Booking System

A full-stack bus booking application built with React and Spring Boot. Users can search bus routes, view available buses, check seat availability, and book tickets.

## 🚀 Technologies Used

**Frontend:** React.js, JavaScript, HTML5, CSS3, Vite

**Backend:** Java, Spring Boot, Spring Data JPA, REST API, Maven

**Database:** H2 Database

**Tools:** VS Code, Eclipse IDE, Postman, Git and GitHub

## ✨ Features

- Search bus routes
- View available buses
- Check seat availability
- Book bus tickets
- Frontend and backend integration through REST APIs

## 📸 Screenshots

![Home Page](screenshots/home.png)
![Booking Page](screenshots/booking.png)

## 🔌 API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/buses` | Get all available buses |
| POST | `/api/bookings` | Book a ticket |

## 📂 Project Structure

```text
Bus-Booking-System/
│
├── bus-booking-backend/
│   ├── src/
│   └── pom.xml
│
├── bus-booking-frontend/
│   ├── src/
│   ├── public/
│   └── package.json
│
└── README.md
```

## ⚙️ Installation and Setup

### Prerequisites

- Java JDK 21
- Node.js and npm
- Maven

### 1. Clone the Repository

```bash
git clone https://github.com/kou-sika/Bus-Booking-System.git
```

### 2. Run the Backend

1. Open the `bus-booking-backend` folder in Eclipse.
2. Run the Spring Boot application.
3. The backend runs at `http://localhost:8080`.

### 3. Run the Frontend

1. Open the `bus-booking-frontend` folder in VS Code.
2. Run these commands:

```bash
npm install
npm run dev
```

3. Open the local URL shown in your terminal (usually `http://localhost:5173`).

## 👩‍💻 Author

**Kousika J**

- GitHub: [kou-sika](https://github.com/kou-sika)
- LinkedIn: [kousika-j](https://linkedin.com/in/kousika-j-a10185302)
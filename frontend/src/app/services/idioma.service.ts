
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Idioma } from './candidato.service';

@Injectable({
  providedIn: 'root'
})
export class IdiomaService {

  private readonly apiUrl = 'http://localhost:8080/api/idiomas';

  constructor(private http: HttpClient) {}

  listar(): Observable<Idioma[]> {
    return this.http.get<Idioma[]>(this.apiUrl);
  }
}
